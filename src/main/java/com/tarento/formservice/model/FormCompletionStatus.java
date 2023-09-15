package com.tarento.formservice.model;

public class FormCompletionStatus {
	private String status;
	private String dataObject;
	private String userID;
	private Long formID;
	
	
	
	public FormCompletionStatus(String status, String dataObject, String userID, Long formID) {
		super();
		this.status = status;
		this.dataObject = dataObject;
		this.userID = userID;
		this.formID = formID;
	}

	public Long getFormID() {
		return formID;
	}

	public void setFormID(Long formID) {
		this.formID = formID;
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
	public String getDataObject() {
		return dataObject;
	}

	public void setDataObject(String dataObject) {
		this.dataObject = dataObject;
	}

	public String getUserID() {
		return userID;
	}
	public void setUserID(String userID) {
		this.userID = userID;
	}

	@Override
	public String toString() {
		return "{\"status\":\"" + status + "\", \"dataObject\":\"" + dataObject + "\", \"userID\":\"" + userID
				+ "\", \"formID\":\"" + formID + "\"}";
	}
}
