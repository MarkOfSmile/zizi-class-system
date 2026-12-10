package cn.fish.cloud.classbuddy.file.operate.impl;

import cn.fish.cloud.classbuddy.file.operate.ServaFile;
import cn.fish.cloud.classbuddy.file.operate.StreamingFileWriter;
import cn.fish.cloud.classbuddy.file.operate.config.ServaFileConfig;
import cn.hutool.core.lang.id.NanoId;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;

import java.io.*;

@Slf4j
public class ServaDefaultFile implements ServaFile {

    private final ServaFileConfig servaFileConfig;

    public ServaDefaultFile(ServaFileConfig servaFileConfig) {
        this.servaFileConfig = servaFileConfig;
        log.info(servaFileConfig.toString());
    }


    @Override
    public InputStream getInputStream(@NonNull String fileId) throws IOException {
        return new FileInputStream(getFilePath(fileId));
    }

    @Override
    public File getFile(@NonNull String fileId) {
        return new File(getFilePath(fileId));
    }

    @Override
    public String upload(InputStream inputStream) {
        String fileId = getFileId();
        upload(inputStream, fileId);
        return fileId;
    }

    @Override
    public String upload(File file) {
        try (InputStream inputStream = new FileInputStream(file)) {
            return upload(inputStream);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
        return null;
    }

    @Override
    public String allocateFileId() {
        return getFileId();
    }

    @Override
    public OutputStream openWriteStream(String fileId) throws IOException {
        File dest = new File(getFilePath(fileId));
        cn.hutool.core.io.FileUtil.mkParentDirs(dest);
        return new FileOutputStream(dest, false);
    }

    @Override
    public String uploadDirect(StreamingFileWriter writer) throws IOException {
        String fileId = allocateFileId();
        try (OutputStream out = openWriteStream(fileId)) {
            writer.writeTo(out);
            out.flush();
            return fileId;
        } catch (Exception e) {
            try {
                delete(fileId);
            } catch (Exception cleanup) {
                log.debug("cleanup partial upload failed, fileId={}", fileId, cleanup);
            }
            if (e instanceof IOException ie) {
                throw ie;
            }
            if (e instanceof RuntimeException re) {
                throw re;
            }
            throw new IOException(e);
        }
    }

    @Override
    public String upload(InputStream inputStream, String fileId) {
        String filePath = getFilePath(fileId);
        cn.hutool.core.io.FileUtil.writeFromStream(inputStream, new File(filePath));
        return fileId;
    }

    @Override
    public void cover(InputStream inputStream, @NonNull String fileId) {
        delete(fileId);
        upload(inputStream, fileId);
    }

    @Override
    public void cover(File file, String fileId) {
        delete(fileId);
        try (InputStream inputStream = new FileInputStream(file)) {
            upload(inputStream, fileId);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
    }

    @Override
    public void delete(@NonNull String... fileIds) {
        for (String fileId : fileIds) {
            delete(fileId);
        }
    }

    @Override
    public String copy(String fileId) {
        String fileIdNew = getFileId();
        cn.hutool.core.io.FileUtil.copy(getFilePath(fileId), getFilePath(fileIdNew), false);
        return fileIdNew;
    }

    @Override
    public boolean exists(String fileId) {
        return new File(getFilePath(fileId)).exists();
    }

    private void delete(@NonNull String fileId) {
        File file = new File(getFilePath(fileId));
        if (file.exists()) {
            boolean delete = file.delete();
            if (!delete) {
                log.debug("delete file fail");
            }
        }
    }

    @Override
    public Resource getFileResource(String fileId) {
        return new FileSystemResource(getFile(fileId));
    }

    private String getFilePath(String fileId) {
        return getResourcesPath().concat(File.separator).concat(fileId);
    }

    private String getResourcesPath() {
        return servaFileConfig.getResourcesPath();
    }

    private String getFileId() {
        return NanoId.randomNanoId();
    }
}