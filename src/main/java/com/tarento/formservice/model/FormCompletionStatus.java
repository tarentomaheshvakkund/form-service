package com.tarento.formservice.model;

public class FormCompletionStatus {
	private String status;
	private Object dataObject;
	private String userID;
	private Long formID;
	
	
	
	public FormCompletionStatus(String status, Object dataObject, String userID, Long formID) {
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
	public Object getDataObject() {
		return dataObject;
	}

	public void setDataObject(Object dataObject) {
		this.dataObject = dataObject;
	}

	public String getUserID() {
		return userID;
	}
	public void setUserID(String userID) {
		this.userID = userID;
	}
}
