package com.paubox.data;

import java.util.LinkedHashMap;
import java.util.Map;

public class MarketingListRequest {

	private Integer limit;
	private String after;
	private String before;
	private Map<String, Object> params = new LinkedHashMap<String, Object>();

	public Integer getLimit() { return limit; }
	public void setLimit(Integer limit) { this.limit = limit; }

	public String getAfter() { return after; }
	public void setAfter(String after) { this.after = after; }

	public String getBefore() { return before; }
	public void setBefore(String before) { this.before = before; }

	public Map<String, Object> getParams() { return params; }
	public void setParams(Map<String, Object> params) { this.params = params; }

	public MarketingListRequest setParam(String name, Object value) {
		this.params.put(name, value);
		return this;
	}
}
