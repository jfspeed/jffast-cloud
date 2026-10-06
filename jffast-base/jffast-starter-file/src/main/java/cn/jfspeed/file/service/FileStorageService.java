package cn.jfspeed.file.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * @author jffast
 */
public interface FileStorageService {

    String uploadFile(String prefix, String filename, MultipartFile file);

    String uploadImgFile(String prefix, String filename, MultipartFile file);

    String uploadHtmlFile(String prefix, String filename, InputStream inputStream);

    void delete(String pathUrl);

    byte[] downloadFile(String pathUrl);
}