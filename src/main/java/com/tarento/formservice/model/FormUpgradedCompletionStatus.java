package com.tarento.formservice.model;

public class FormUpgradedCompletionStatus {
	private String userID;
	private Integer rating;
	private Long timestamp;
	private Boolean submitted;
	private String userType;
	private String activityDesc;
	private Long activityID;
	private String originPlatform;
	
	public FormUpgradedCompletionStatus() {
		super();
	}
	
	

	public FormUpgradedCompletionStatus(String userID, Integer rating, Long timestamp, Boolean submitted, String userType, String activityDesc,
			Long activityID, String originPlatform) {
		super();
		this.userID = userID;
		this.rating = rating;
		this.timestamp = timestamp;
		this.submitted = submitted;
		this.userType = userType;
		this.activityDesc = activityDesc;
		this.activityID = activityID;
		this.originPlatform = originPlatform;
	}



	public String getUserID() {
		return userID;
	}
	public void setUserID(String userID) {
		this.userID = userID;
	}
	public Integer getRating() {
		return rating;
	}
	public void setRating(Integer rating) {
		this.rating = rating;
	}
	public Long getTimestamp() {
		return timestamp;
	}
	public void setTimestamp(Long timestamp) {
		this.timestamp = timestamp;
	}

	public Boolean getSubmitted() {
		return submitted;
	}

	public void setSubmitted(Boolean submitted) {
		this.submitted = submitted;
	}

	public String getUserType() {
		return userType;
	}

	public void setUserType(String userType) {
		this.userType = userType;
	}

	public String getActivityDesc() {
		return activityDesc;
	}

	public void setActivityDesc(String activityDesc) {
		this.activityDesc = activityDesc;
	}

	public Long getActivityID() {
		return activityID;
	}

	public void setActivityID(Long activityID) {
		this.activityID = activityID;
	}

	public String getOriginPlatform() {
		return originPlatform;
	}

	public void setOriginPlatform(String originPlatform) {
		this.originPlatform = originPlatform;
	}
	
}

