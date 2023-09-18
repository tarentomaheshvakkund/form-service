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
	//a util class to handle specific NPS surveys
	public static String getRating(Object formObj) {
		String formJson = new Gson().toJson(formObj);
		logger.info(formJson);
		JSONObject jObj = new JSONObject(formJson);
		Iterator<String> formParams = jObj.keys();
		while(formParams.hasNext()) {
			String parameter = formParams.next();
			logger.debug(parameter);
			if(parameter.toLowerCase().contains("rate")) {
				return jObj.getString(parameter);
			}
		}
		return null;
	}
	
}
