package com.tarento.formservice.model;

public class FormCompletionStatus {
	private String status;
	private IncomingData formData;
	private String userID;
	
	public FormCompletionStatus(String status, IncomingData formData, String userID) {
		super();
		this.status = status;
		this.formData = formData;
		this.userID = userID;
	}
	
	public FormCompletionStatus() {
		super();
	}

	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public IncomingData getFormData() {
		return formData;
	}
	public void setFormData(IncomingData formData) {
		this.formData = formData;
	}
	public String getUserID() {
		return userID;
	}
	public void setUserID(String userID) {
		this.userID = userID;
	}
}
