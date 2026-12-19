package com.cotra.photo.dto;

import java.util.List;

/*批量移动照片。locationId 为 null 时转为未分类*/
public class MovePhotosRequest {

    private List<Integer> photoIds;
    private Integer locationId;

    public MovePhotosRequest() {}

    public List<Integer> getPhotoIds() { return photoIds; }
    public void setPhotoIds(List<Integer> photoIds) { this.photoIds = photoIds; }

    public Integer getLocationId() { return locationId; }
    public void setLocationId(Integer locationId) { this.locationId = locationId; }
}
