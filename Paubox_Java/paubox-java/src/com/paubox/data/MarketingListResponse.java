package com.paubox.data;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

public class MarketingListResponse {

	private String object;

	@JsonProperty("has_more")
	private boolean hasMore;

	private List<JsonNode> data;

	public String getObject() { return object; }
	public void setObject(String object) { this.object = object; }

	public boolean isHasMore() { return hasMore; }
	public void setHasMore(boolean hasMore) { this.hasMore = hasMore; }

	public List<JsonNode> getData() { return data; }
	public void setData(List<JsonNode> data) { this.data = data; }
}
