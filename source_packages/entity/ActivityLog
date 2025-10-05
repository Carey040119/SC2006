package source_packages.entity;

import java.util.Date;
import java.util.UUID;


public class ActivityLog {

    private String activityId; 
    private String type;       
    private Date timestamp;      


    public ActivityLog(String type) {
        this.activityId = UUID.randomUUID().toString(); 
        this.type = type;
        this.timestamp = new Date(); 
    }

    public void recordActivity() {
        System.out.println("Activity Recorded: " + type + " at " + timestamp);
    }

    public String getActivityId() {
        return activityId;
    }

    public String getType() {
        return type;
    }

    public Date getTimestamp() {
        return timestamp;
    }
}
