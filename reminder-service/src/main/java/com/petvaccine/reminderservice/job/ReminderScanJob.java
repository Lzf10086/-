package com.petvaccine.reminderservice.job;

import com.petvaccine.reminderservice.service.ReminderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 每日定时扫描接种档案，生成到期接种提醒。
 * 启动后执行一次全量扫描，保证首次部署时提醒数据即时可用。
 */
@Component
public class ReminderScanJob {

    private static final Logger log = LoggerFactory.getLogger(ReminderScanJob.class);

    private final ReminderService reminderService;

    public ReminderScanJob(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @Scheduled(cron = "${petvaccine.reminder.cron:0 0 8 * * ?}")
    public void dailyScan() {
        var stat = reminderService.scan("SCHEDULED", null);
        log.info("每日提醒扫描完成：{}", stat);
    }

    /** 启动后延迟执行一次，等待其余服务完成数据初始化；幂等去重保证不会重复生成提醒。 */
    @Scheduled(initialDelayString = "${petvaccine.reminder.startup-scan-delay-ms:30000}",
            fixedDelay = 24 * 60 * 60 * 1000L)
    public void scanAfterStartup() {
        try {
            var stat = reminderService.scan("STARTUP", null);
            log.info("启动提醒扫描完成：{}", stat);
        } catch (Exception e) {
            log.warn("启动提醒扫描失败：{}", e.getMessage());
        }
    }
}
