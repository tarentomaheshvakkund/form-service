package com.tarento.formservice.utils;

import java.util.Iterator;

import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.tarento.formservice.controllers.FormsController;

public class NPSUtil {
	public static final Logger logger = LoggerFactory.getLogger(NPSUtil.class);
	@Autowired
	public Gson gson;

	// a util class to handle specific NPS surveys
	public static Integer getRating(Object formObj) {
		String formJson = new Gson().toJson(formObj);
		JSONObject jObj = new JSONObject(formJson);
		Iterator<String> formParams = jObj.keys();
		try {
			while (formParams.hasNext()) {
				String parameter = formParams.next();
				logger.info(parameter);
				if (parameter.toLowerCase().contains("dataobject")) {
					JSONObject surveyData = jObj.getJSONObject(parameter);
					logger.info(surveyData.toString());
					Iterator<String> surveyKeys = surveyData.keys();
					while (surveyKeys.hasNext()) {
						String possibleRating = surveyKeys.next();
						logger.info(possibleRating);
						if (possibleRating.toLowerCase().contains("rate")) {
							logger.info("extracting rating : " +surveyData.getInt(possibleRating)); 
							return surveyData.getInt(possibleRating);
						}
					}
				}
			}
		} catch (Exception e) {
			logger.error(e.getMessage());
		}
		return null;
	}
	

}
