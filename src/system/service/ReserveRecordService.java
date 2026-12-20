package system.service;

import system.common.*;
import system.common.annotation.OperationLog;
import system.common.util.ThreadPoolUtil;
import system.dao.*;
import system.entity.*;
import system.enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

/**
 * 预约业务逻辑类（V5.1 并发安全 + 线程池异步统计）
 */
@SuppressWarnings("unused")
public class ReserveRecordService {

    private static final ReserveRecordService INSTANCE = new ReserveRecordService();
    private ReserveRecordService() {}
    public static ReserveRecordService getInstance() {
        return INSTANCE;
    }

    private final ReserveRecordDao reserveDao = DaoFactory.getReserveRecordDao();
    private final ResourceDao resourceDao = DaoFactory.getResourceDao();

    // 并发安全锁：保护内存/文件共享数据的读写
    private final Object dataLock = new Object();

    // ================= 核心业务（同步执行 + 加锁） =================

    @OperationLog("提交预约申请")
    public Result<Void> submitReserve(String resourceId, String username,
                                      LocalDateTime start, LocalDateTime end, String remark) {
        synchronized (dataLock) {
            List<CampusResource> resList = resourceDao.findAllResources();
            CampusResource res = resList.stream().filter(r -> r.getId().equals(resourceId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("资源不存在！"));
            if (!"AVAILABLE".equals(res.getStatus())) {
                throw new BusinessException("该资源当前不可预约！");
            }
            if (start.isAfter(end)) {
                throw new BusinessException("开始时间不能晚于结束时间！");
            }
            if (end.isBefore(LocalDateTime.now())) {
                throw new BusinessException("结束时间不能早于当前时间！");
            }

            List<ReserveRecord> records = reserveDao.findAllReserves();
            boolean conflict = records.stream()
                    .filter(r -> r.getResourceId().equals(resourceId))
                    .filter(r -> r.getStatus() == ReserveStatus.PASS)
                    .anyMatch(r -> start.isBefore(r.getReserveEndTime()) && r.getReserveStartTime().isBefore(end));
            if (conflict){
                throw new BusinessException("预约失败：该时间段已被占用！");
            }

            String recordId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            records.add(new ReserveRecord(recordId, resourceId, username, LocalDateTime.now(), start,
                    end, ReserveStatus.PENDING, remark));
            reserveDao.saveAllReserves(records);
            return Result.success("预约申请已提交！单号：" + recordId);
        }
    }

    public Result<List<ReserveRecord>> getMyReserves(String username) {
        synchronized (dataLock) {
            List<ReserveRecord> list = reserveDao.findAllReserves().stream()
                    .filter(r -> r.getApplicantUsername().equals(username)).collect(Collectors.toList());
            if (list.isEmpty()) {
                return Result.fail("暂无预约记录。");
            }
            return Result.success("查询成功", list);
        }
    }

    @OperationLog("取消预约")
    public Result<Void> cancelReserve(String recordId, String username) {
        synchronized (dataLock) {
            List<ReserveRecord> records = reserveDao.findAllReserves();
            ReserveRecord record = records.stream().filter(r -> r.getRecordId().equals(recordId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("找不到该预约记录！"));
            if (!record.getApplicantUsername().equals(username)) {
                throw new PermissionDeniedException("无权取消他人预约！");
            }
            if (record.getStatus() == ReserveStatus.CANCEL){
                throw new BusinessException("该预约已取消，请勿重复操作！");
            }
            if (record.getStatus() == ReserveStatus.REJECT){
                throw new BusinessException("已驳回的预约不可取消！");
            }
            if (record.getStatus() != ReserveStatus.PENDING && record.getStatus() != ReserveStatus.PASS) {
                throw new BusinessException("当前状态不可取消！");
            }
            if (record.getStatus() == ReserveStatus.PASS) {
                List<CampusResource> resList = resourceDao.findAllResources();
                resList.stream().filter(r -> r.getId().equals(record.getResourceId()))
                        .findFirst().ifPresent(r -> r.setStatus("AVAILABLE"));
                resourceDao.saveAllResources(resList);
            }
            record.setStatus(ReserveStatus.CANCEL);
            reserveDao.saveAllReserves(records);
            return Result.success("预约已取消！");
        }
    }

    @OperationLog("审核预约")
    public Result<Void> auditReserve(String recordId, boolean isPass, String rejectReason) {
        synchronized (dataLock) {
            List<ReserveRecord> records = reserveDao.findAllReserves();
            ReserveRecord record = records.stream().filter(r -> r.getRecordId().equals(recordId)).findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("找不到该预约记录！"));
            if (record.getStatus() != ReserveStatus.PENDING) {
                throw new BusinessException("操作失败：只能审核状态为【待审核】的预约！");
            }
            record.setAuditTime(LocalDateTime.now());
            if (isPass) {
                record.setStatus(ReserveStatus.PASS);
                List<CampusResource> resList = resourceDao.findAllResources();
                resList.stream().filter(r -> r.getId().equals(record.getResourceId()))
                        .findFirst().ifPresent(r -> r.setStatus("OCCUPIED"));
                resourceDao.saveAllResources(resList);
            } else {
                record.setStatus(ReserveStatus.REJECT);
                record.setRejectReason(rejectReason);
            }
            reserveDao.saveAllReserves(records);
            return Result.success("审核完成！");
        }
    }

    public Result<List<ReserveRecord>> getAllReserves() {
        synchronized (dataLock) {
            List<ReserveRecord> list = reserveDao.findAllReserves();
            if (list.isEmpty()){
                return Result.fail("系统暂无预约记录。");
            }
            return Result.success("查询成功", list);
        }
    }

    public Result<List<ReserveRecord>> searchReserves(String username, String status) {
        synchronized (dataLock) {
            List<ReserveRecord> list = reserveDao.findAllReserves().stream()
                    .filter(r -> username.trim().isEmpty() || r.getApplicantUsername().contains(username))
                    .filter(r -> status.trim().isEmpty() || r.getStatus().name().equals(status))
                    .collect(Collectors.toList());
            if (list.isEmpty()){
                return Result.fail("未找到匹配的预约记录。");
            }
            return Result.success("查询成功", list);
        }
    }

    // ================= V5.1 异步统计（线程池执行） =================

    public Result<List<ResourceStatDTO>> calculateResourceStats() {
        try {
            Future<Result<List<ResourceStatDTO>>> future = ThreadPoolUtil.submitTask(this::calculateResourceStatsSync);
            return future.get();
        } catch (Exception e) {
            return Result.fail("异步统计异常：" + e.getMessage());
        }
    }

    private Result<List<ResourceStatDTO>> calculateResourceStatsSync() {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        if (records.isEmpty()) {
            return Result.fail("暂无预约数据可供统计。");
        }
        List<CampusResource> resources = resourceDao.findAllResources();
        Map<String, List<ReserveRecord>> groupMap = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId));
        List<ResourceStatDTO> statList = groupMap.entrySet().stream()
                .map(entry -> {
                    String rid = entry.getKey();
                    List<ReserveRecord> list = entry.getValue();
                    long total = list.size();
                    long pass = list.stream().filter(r -> r.getStatus() == ReserveStatus.PASS).count();
                    long reject = list.stream().filter(r -> r.getStatus() == ReserveStatus.REJECT).count();
                    long cancel = list.stream().filter(r -> r.getStatus() == ReserveStatus.CANCEL).count();
                    double rate = total == 0 ? 0 : (double) pass / total;
                    String resName = resources.stream().filter(r -> r.getId().equals(rid))
                            .findFirst().map(CampusResource::getName).orElse("资源已删除");
                    return new ResourceStatDTO(rid, resName, total, pass, reject, cancel, rate);
                })
                .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed())
                .collect(Collectors.toList());
        return Result.success("资源统计成功", statList);
    }

    public Result<List<ResourceStatDTO>> rankPopularResources(int topN) {
        try {
            Future<Result<List<ResourceStatDTO>>> future = ThreadPoolUtil.submitTask(() -> {
                Result<List<ResourceStatDTO>> allStats = calculateResourceStatsSync();
                if (!allStats.isSuccess()) {
                    return allStats;
                }
                List<ResourceStatDTO> ranked = allStats.getData().stream()
                        .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed())
                        .limit(Math.max(topN, 1))
                        .collect(Collectors.toList());
                return Result.success("TOP " + topN + " 热度排行查询成功", ranked);
            });
            return future.get();
        } catch (Exception e) {
            return Result.fail("异步排行异常：" + e.getMessage());
        }
    }

    public Result<List<String>> calculateUserStats() {
        try {
            Future<Result<List<String>>> future = ThreadPoolUtil.submitTask(() -> {
                List<ReserveRecord> records = reserveDao.findAllReserves();
                if (records.isEmpty()) {
                    return Result.fail("暂无预约数据。");
                }
                Map<String, List<ReserveRecord>> userGroup = records.stream()
                        .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername));
                List<String> resultList = userGroup.entrySet().stream()
                        .map(entry -> {
                            String user = entry.getKey();
                            List<ReserveRecord> list = entry.getValue();
                            long total = list.size();
                            long pass = list.stream().filter(r -> r.getStatus() == ReserveStatus.PASS).count();
                            long reject = list.stream().filter(r -> r.getStatus() == ReserveStatus.REJECT).count();
                            return "用户:" + user + " | 总提交:" + total + " | 通过:" + pass + " | 驳回:" + reject;
                        })
                        .collect(Collectors.toList());
                return Result.success("用户统计成功", resultList);
            });
            return future.get();
        } catch (Exception e) {
            return Result.fail("异步用户统计异常：" + e.getMessage());
        }
    }

    public Result<String> calculateGlobalStatusStats() {
        try {
            Future<Result<String>> future = ThreadPoolUtil.submitTask(() -> {
                List<ReserveRecord> records = reserveDao.findAllReserves();
                if (records.isEmpty()) {
                    return Result.fail("暂无预约数据。");
                }
                Map<ReserveStatus, Long> statusCount = records.stream()
                        .collect(Collectors.groupingBy(ReserveRecord::getStatus, Collectors.counting()));
                long pending = statusCount.getOrDefault(ReserveStatus.PENDING, 0L);
                long pass = statusCount.getOrDefault(ReserveStatus.PASS, 0L);
                long reject = statusCount.getOrDefault(ReserveStatus.REJECT, 0L);
                long cancel = statusCount.getOrDefault(ReserveStatus.CANCEL, 0L);
                String summary = "全局预约汇总 -> 待审核:" + pending + " | 通过:" + pass
                        + " | 驳回:" + reject + " | 取消:" + cancel + " | 总计:" + records.size();
                return Result.success(summary);
            });
            return future.get();
        } catch (Exception e) {
            return Result.fail("异步全局统计异常：" + e.getMessage());
        }
    }
}