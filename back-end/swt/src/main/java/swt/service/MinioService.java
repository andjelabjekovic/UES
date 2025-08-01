package swt.service;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;

import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.errors.MinioException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MinioService {

    @Value("${minio.bucket}")
    private String bucket;

    private final MinioClient minioClient;

   public String upload(MultipartFile file, String prefix) {
    try {
        boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }

        String originalFilename = file.getOriginalFilename().replaceAll(" ", "_");
        String filename = prefix + "/" + UUID.randomUUID() + "_" + originalFilename;

        InputStream stream = file.getInputStream();

        minioClient.putObject(
            PutObjectArgs.builder()
                .bucket(bucket)
                .object(filename)
                .stream(stream, file.getSize(), -1)
                .contentType(file.getContentType())
                .build()
        );

        return "/" + filename;
    } catch (Exception e) {
        throw new RuntimeException("Greška pri uploadu u MinIO: " + e.getMessage());
    }
 }

}
