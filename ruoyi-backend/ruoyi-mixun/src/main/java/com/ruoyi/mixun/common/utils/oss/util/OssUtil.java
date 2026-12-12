package com.ruoyi.mixun.common.utils.oss.util;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.oss.event.ProgressListener;
import com.aliyun.oss.model.*;
import com.google.common.collect.Lists;
import com.ruoyi.mixun.common.utils.oss.properties.OssProperties;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.logging.log4j.util.Strings;
import org.springframework.context.annotation.Lazy;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * The type Oss util.
 */
@Lazy
@Slf4j
@com.ruoyi.mixun.integration.MixunEnabled
@Component("com.ruoyi.mixun.common.utils.oss.util.OssUtil")
@RequiredArgsConstructor
public class OssUtil {
//    @Resource(name = ThreadPoolConstant.HEAVY_EXECUTOR)
//    private final ThreadPoolTaskExecutor heavyExecutor;

    @Getter
    private final OssProperties ossProperties;

    /**
     * 请不要直接使用该变量，用 getOssClient() 代替
     */
    @Nullable
    private OSS ossClient;

    private OSS getOssClient() {
        if (Objects.nonNull(ossClient)) {
            return ossClient;
        }
        synchronized (OssUtil.class) {
            if (Objects.nonNull(ossClient)) {
                return ossClient;
            }
            ossClient = new OSSClientBuilder().build(ossProperties.getEndpoint(), ossProperties.getAccessKey(), ossProperties.getAccessSecret());
        }
        return ossClient;
    }


    /**
     * Async delete object.
     *
     * @param bucketName the bucket name
     * @param ossKey     the oss key
     */
    public void asyncDeleteObject(String bucketName, String ossKey) {
//        heavyExecutor.execute(() -> getOssClient().deleteObject(bucketName, ossKey));
    }

    /**
     * Async delete objects.
     *
     * @param bucketName the bucket name
     * @param keys       the keys
     */
    public void asyncDeleteObjects(String bucketName, List<String> keys) {
//        heavyExecutor.execute(() -> {
//            DeleteObjectsRequest deleteObjectsRequest = new DeleteObjectsRequest(bucketName);
//            deleteObjectsRequest.setKeys(keys);
//            getOssClient().deleteObjects(deleteObjectsRequest);
//        });
    }

    /**
     * Async delete symlink 及 Object.
     *
     * @param bucketName   the bucket name
     * @param symlinkKey   the symlink key
     * @param deleteTarget the delete target
     */
    public void asyncDeleteSymlink(String bucketName, String symlinkKey, boolean deleteTarget) {
//        heavyExecutor.execute(() -> {
//            if (deleteTarget) {
//                String target = getTarget(bucketName, symlinkKey);
//                getOssClient().deleteObject(bucketName, target);
//            }
//
//            getOssClient().deleteObject(bucketName, symlinkKey);
//        });
    }

    /**
     * 根据软链获取原文件对象
     *
     * @param bucketName the bucket name
     * @param symlinkKey the symlink key
     * @return the target
     */
    public String getTarget(String bucketName, String symlinkKey) {
        // 获取软链接以及软链接指向的目标文件名称。
        OSSSymlink symbolicLink = getOssClient().getSymlink(bucketName, symlinkKey);
        return symbolicLink.getTarget();
    }

    /**
     * 多文件对象上传，指定目录，自动生成key，批量上传后返回key列表
     *
     * @param bucketName the bucket name
     * @param dir        the dir
     * @param files      the file list
     * @return string string
     * @throws IOException the io exception
     */
    public Collection<String> putObjects(String bucketName, String dir, Collection<MultipartFile> files) throws IOException {
        Collection<String> paths = Lists.newArrayList();
        for (MultipartFile file : files) {
            paths.add(putObject(bucketName, dir, file));
        }
        return paths;
    }

    /**
     * 指定桶和目录，自动生成key，上传完成后返回oss key
     *
     * @param bucketName the bucket name
     * @param dir        the dir
     * @param file       the file
     * @return the string
     * @throws IOException the io exception
     */
    public String putObject(String bucketName, String dir, MultipartFile file) throws IOException {
        String originalFilename = file.getOriginalFilename();
        String substring = Strings.EMPTY;
        if (StringUtils.isNotEmpty(originalFilename)) {
            substring = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        }
        String filename = DigestUtils.md5Hex(originalFilename + System.currentTimeMillis()) + substring;
        try {
            return putObject(bucketName, genObjectKey(dir, filename), file.getInputStream(), null, null);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw e;
        }
    }


    public String putObjectWithInputStream(String bucketName, String dir, InputStream inputStream, String filename) throws IOException {
        try {
            return putObject(bucketName, genObjectKey(dir, filename), inputStream, null, null);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw e;
        }
    }


    /**
     * 指定桶和key，可以顺便指定软链，上传完后返回软链key
     *
     * @param bucketName       the bucket name
     * @param ossKey           the ossKey
     * @param inStream         the in stream
     * @param symlinkKey       the symlink key
     * @param progressListener the progress listener
     * @return string string
     * @throws IOException the io exception
     */
    public String putObject(String bucketName, String ossKey, InputStream inStream, @Nullable String symlinkKey
            , @Nullable ProgressListener progressListener) throws IOException {
        try {
            //创建上传Object的Metadata
            ObjectMetadata objectMetadata = new ObjectMetadata();
            objectMetadata.setContentLength(inStream.available());

            objectMetadata.setContentType(MimeTypeUtil.getContentType(ossKey.substring(ossKey.lastIndexOf("."))));

            PutObjectRequest putObjectRequest = new PutObjectRequest(bucketName, ossKey, inStream, objectMetadata);
            if (Objects.nonNull(progressListener)) {
                putObjectRequest.withProgressListener(progressListener);
            }
            //上传文件
            PutObjectResult putObjectResult = getOssClient().putObject(putObjectRequest);
            if (Objects.isNull(putObjectResult) || StringUtils.isEmpty(putObjectResult.getETag())) {
                return StringUtils.EMPTY;
            }

            if (StringUtils.isEmpty(symlinkKey)) {
                return ossKey;
            }

            return createSymlink(bucketName, symlinkKey, ossKey);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw e;
        } finally {
            try {
                inStream.close();
            } catch (IOException e) {
                log.error(e.getMessage(), e);
            }
        }
    }

    /**
     * 创建指定key的软链
     *
     * @param bucketName the bucket name
     * @param symlinkKey the symlink key
     * @param targetKey  the target key
     * @return string string
     */
    public String createSymlink(String bucketName, String symlinkKey, String targetKey) {
        try {
            //创建上传Object的Metadata
            ObjectMetadata objectMetadata = new ObjectMetadata();
            objectMetadata.setContentType(MimeTypeUtil.getContentType(targetKey.substring(targetKey.lastIndexOf("."))));

            // 指定创建软链接时是否覆盖同名Object。
            objectMetadata.setHeader("x-oss-forbid-overwrite", "true");
            // 指定Object的访问权限。
            // metadata.setHeader(OSSHeaders.OSS_OBJECT_ACL, CannedAccessControlList.Default);
            // 指定Object的存储类型。
            // metadata.setHeader(OSSHeaders.OSS_STORAGE_CLASS, StorageClass.Standard);
            // 创建CreateSymlinkRequest。
            CreateSymlinkRequest createSymlinkRequest = new CreateSymlinkRequest(bucketName, symlinkKey, targetKey);
            // 设置元信息。
            createSymlinkRequest.setMetadata(objectMetadata);

            // 创建软链接。
            getOssClient().createSymlink(createSymlinkRequest);

            return symlinkKey;
        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 获取指定key的文件并写入输出流
     *
     * @param bucketName the bucket name
     * @param key        the object name
     * @param os         the os
     * @return
     * @throws IOException the io exception
     */
    public void writeObjectToOutputStream(String bucketName, String key, OutputStream os) throws IOException {

        InputStream fis = null;
        try {
            // ossObject包含文件所在的存储空间名称、文件名称、文件元信息以及一个输入流。
            OSSObject ossObject = getOssClient().getObject(bucketName, key);

            // 读取文件内容。
            fis = new BufferedInputStream(ossObject.getObjectContent());
            os = new BufferedOutputStream(os);
            byte[] b = new byte[1024];
            int length;
            while ((length = fis.read(b)) > 0) {
                os.write(b, 0, length);
            }
            // ossObject对象使用完毕后必须关闭，否则会造成连接泄漏，导致请求无连接可用，程序无法正常工作。
            ossObject.close();

        } catch (Exception e) {
            log.error(e.getMessage(), e);
            throw e;
        } finally {
            try {
                os.close();
            } catch (IOException e1) {
                log.error(e1.getMessage(), e1);
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e1) {
                    log.error(e1.getMessage(), e1);
                }
            }
        }
    }

    /**
     * 生成文件对象的oss存储key， dir 必须以/结尾，不能以/开头：   dir1/dir2/
     *
     * @param dir      the dir
     * @param filename the filename
     * @return string string
     */
    public String genObjectKey(String dir, String filename) {
        return ossProperties.getFileDir() + dir + (dir.endsWith("/") ? "" : "/") + filename;
    }

    /**
     * 生成文件对象的oss存储key， dir 必须以/结尾，不能以/开头：   dir1/dir2/
     * 存数据库直接存软链key即可
     *
     * @param dir      the dir
     * @param filename the filename
     * @return string string
     */
    public String genSymlinkKey(String dir, String filename) {
        return ossProperties.getFileDir() + ossProperties.getLinkDir() + dir + (dir.endsWith("/") ? "" : "/") + filename;
    }

    /**
     * 根据域名和Key，生成完成url
     *
     * @param domain the domain
     * @param key    the key
     * @return the string
     */
    public static String genUrl(String domain, String key) {

        return domain + (domain.endsWith("/") ? "" : "/") + key;
    }


    /**
     * 通过oss url创建file
     *
     * @param url
     * @param suffix
     * @return
     */
    public File createFileByUrl(String url, String suffix) {
        return getFileFromBytes(getImageFromNetByUrl(url), suffix);
    }

    /**
     * 根据地址获得数据的字节流
     *
     * @param strUrl 网络连接地址
     * @return
     */
    private byte[] getImageFromNetByUrl(String strUrl) {
        try {
            URL url = new URL(strUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(5 * 1000);
            // 通过输入流获取图片数据
            InputStream inStream = conn.getInputStream();
            // 得到图片的二进制数据
            return readInputStream(inStream);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * 从输入流中获取数据
     *
     * @param inStream 输入流
     * @return
     * @throws Exception
     */
    private byte[] readInputStream(InputStream inStream) throws Exception {
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        byte[] buffer = new byte[1024];
        int len = 0;
        while ((len = inStream.read(buffer)) != -1) {
            outStream.write(buffer, 0, len);
        }
        inStream.close();
        return outStream.toByteArray();
    }

    // 创建临时文件
    private File getFileFromBytes(byte[] b, String suffix) {
        BufferedOutputStream stream = null;
        File file = null;
        try {
            file = File.createTempFile("pattern", "." + suffix);
            FileOutputStream fstream = new FileOutputStream(file);
            stream = new BufferedOutputStream(fstream);
            stream.write(b);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (stream != null) {
                try {
                    stream.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        return file;
    }
}
