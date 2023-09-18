package com.tarento.formservice.utils;

import java.util.Iterator;

import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

public class NPSUtil {
	
	@Autowired
	public Gson gson;
	//a util class to handle specific NPS surveys
	public static String getRating(Object formObj) {
		String formJson = new Gson().toJson(formObj);
		JSONObject jObj = new JSONObject(formJson);
		Iterator<String> formParams = jObj.keys();
		while(formParams.hasNext()) {
			String parameter = formParams.next();
			if(parameter.toLowerCase().contains("rate")) {
				return jObj.getString(parameter);
			}
		}
		return null;
	}
	
}
