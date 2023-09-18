package com.tarento.formservice.model;

public class FormCompletionStatus {
	private String userID;
	private Integer rating;
	private Long timestamp;
	private Boolean submitted;
	
	public FormCompletionStatus() {
		super();
	}
	
	public FormCompletionStatus(String userID, Integer rating, Long timestamp, Boolean submitted) {
		super();
		this.userID = userID;
		this.rating = rating;
		this.timestamp = timestamp;
		this.submitted = submitted;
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
	
}
