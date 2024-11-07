package com.tarento.formservice.model;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class IncomingData {
	
	public static final Logger logger = LoggerFactory.getLogger(IncomingData.class);

	private Long id;
	private Long formId;
	private String title;
	private String applicationId;
	private String recordId;
	private int version;
	private Long timestamp;
	private Object dataObject;
	private Object inspectorDataObject;
	private Object inspectorSummaryDataObject;
//	private String formData;
	private Map<String, Object> formData;  // Updated to handle Map structure
	private String status;
	private String userType;
	private String notes;
	private List<Object> comments;
	private AssignApplication inspection;

	private String createdBy;
	private String createdDate;
	private String updatedBy;
	private String updatedDate;
	private Long reviewedBy;
	private String reviewedDate;
	private String inspectionDate;
	private String inspectionCompletedDate;
	private Object user;
	
	
	public Long getId() {
		return id;
	}
	public void setId(Long id) {
		this.id = id;
	}
	public Long getFormId() {
		return formId;
	}
	public void setFormId(Long formId) {
		this.formId = formId;
	}
	public String getTitle() {
		return title;
	}
	public void setTitle(String title) {
		this.title = title;
	}
	public String getApplicationId() {
		return applicationId;
	}
	public void setApplicationId(String applicationId) {
		this.applicationId = applicationId;
	}
	public String getRecordId() {
		return recordId;
	}
	public void setRecordId(String recordId) {
		this.recordId = recordId;
	}
	public int getVersion() {
		return version;
	}
	public void setVersion(int version) {
		this.version = version;
	}
	public Long getTimestamp() {
		return timestamp;
	}
	public void setTimestamp(Long timestamp) {
		this.timestamp = timestamp;
	}
	public Object getDataObject() {
		return dataObject;
	}
	public void setDataObject(Object dataObject) {
		this.dataObject = dataObject;
	}
	public Object getInspectorDataObject() {
		return inspectorDataObject;
	}
	public void setInspectorDataObject(Object inspectorDataObject) {
		this.inspectorDataObject = inspectorDataObject;
	}
	public Object getInspectorSummaryDataObject() {
		return inspectorSummaryDataObject;
	}
	public void setInspectorSummaryDataObject(Object inspectorSummaryDataObject) {
		this.inspectorSummaryDataObject = inspectorSummaryDataObject;
	}
//	public String getFormData() {
//		return formData;
//	}
//	public void setFormData(String formData) {
//		this.formData = formData;
//	}


	public Map<String, Object> getFormData() {
		return formData;
	}

	public void setFormData(Map<String, Object> formData) {
		this.formData = formData;
	}

	public String getStatus() {
		return status;
	}
	public void setStatus(String status) {
		this.status = status;
	}
	public String getNotes() {
		return notes;
	}
	public void setNotes(String notes) {
		this.notes = notes;
	}
	public List<Object> getComments() {
		return comments;
	}
	public void setComments(List<Object> comments) {
		this.comments = comments;
	}
	public AssignApplication getInspection() {
		return inspection;
	}
	public void setInspection(AssignApplication inspection) {
		this.inspection = inspection;
	}
	public String getCreatedBy() {
		return createdBy;
	}
	public void setCreatedBy(String createdBy) {
		this.createdBy = createdBy;
	}
	public String getCreatedDate() {
		return createdDate;
	}
	public void setCreatedDate(String createdDate) {
		this.createdDate = createdDate;
	}
	public String getUpdatedBy() {
		return updatedBy;
	}
	public void setUpdatedBy(String updatedBy) {
		this.updatedBy = updatedBy;
	}
	public String getUpdatedDate() {
		return updatedDate;
	}
	public void setUpdatedDate(String updatedDate) {
		this.updatedDate = updatedDate;
	}
	public Long getReviewedBy() {
		return reviewedBy;
	}
	public void setReviewedBy(Long reviewedBy) {
		this.reviewedBy = reviewedBy;
	}
	public String getReviewedDate() {
		return reviewedDate;
	}
	public void setReviewedDate(String reviewedDate) {
		this.reviewedDate = reviewedDate;
	}
	public String getInspectionDate() {
		return inspectionDate;
	}
	public void setInspectionDate(String inspectionDate) {
		this.inspectionDate = inspectionDate;
	}
	public String getInspectionCompletedDate() {
		return inspectionCompletedDate;
	}
	public void setInspectionCompletedDate(String inspectionCompletedDate) {
		this.inspectionCompletedDate = inspectionCompletedDate;
	}
	public String getUserType() {
		return userType;
	}
	public void setUserType(String userType) {
		this.userType = userType;
	}

	public boolean dataObjectMissingOrEmpty() {
		System.out.println(this.dataObject.toString());
		System.out.println(this.dataObject == null);
		System.out.println(this.dataObject.toString().isEmpty());
		System.out.println(this.dataObject.toString().equals("{}"));
		if(this.dataObject == null || this.dataObject.toString().isEmpty() || this.dataObject.toString().equals("{}")){
			return true;
		}
		return false;
	}
}

