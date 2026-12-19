package com.cotra.photo.dto;

import java.util.List;

/*批量删除照片*/
public class PhotoIdsRequest {

    private List<Integer> photoIds;

    public PhotoIdsRequest() {}

    public List<Integer> getPhotoIds() { return photoIds; }
    public void setPhotoIds(List<Integer> photoIds) { this.photoIds = photoIds; }
}
