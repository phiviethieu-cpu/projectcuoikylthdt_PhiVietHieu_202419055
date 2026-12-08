package vn.edu.hust.timemanager.notification;

import vn.edu.hust.timemanager.model.ReminderNotification;

/**
 * Người nghe nhắc việc (Observer). Kênh báo nào cũng chỉ cần cài hàm này
 * rồi đăng ký với ReminderService.
 */
public interface NotificationListener {

    void onReminder(ReminderNotification reminder);
}
