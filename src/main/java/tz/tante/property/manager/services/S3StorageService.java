package tz.tante.property.manager.services;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import tz.tante.property.manager.exceptions.TanteException;

import java.io.IOException;
import java.util.UUID;

@Service
public class S3StorageService
{
  private static final long MAX_FILE_SIZE_BYTES = 10L * 1024 * 1024;

  private final S3Client s3Client;

  @Value("${app.storage.s3.bucket}")
  private String bucketName;

  @Value("${app.storage.s3.folder}")
  private String folder;

  public S3StorageService(S3Client s3Client)
  {
    this.s3Client = s3Client;
  }

  public StoredImage uploadFile(MultipartFile file, String propertyCode)
  {
    if (file == null || file.isEmpty())
    {
      throw new TanteException("Property image file is required");
    }
    else if (file.getSize() > MAX_FILE_SIZE_BYTES)
    {
      throw new TanteException("Property image must be smaller than 10MB");
    }
    else if (file.getContentType() == null || !file.getContentType().startsWith("image/"))
    {
      throw new TanteException("Only image files are allowed");
    }
    else
    {
      String  contentType = file.getContentType();
      String originalFilename = getSafeOriginalFilename(file.getOriginalFilename());
      String extension = getFileExtension(originalFilename);
      String normalizedFolder = normalizePathSegment(folder);
      String normalizedPropertyCode = normalizePathSegment(propertyCode);
      String objectName = String.format("%s-%d%s",
        UUID.randomUUID(),
        System.currentTimeMillis(),
        extension.isBlank() ? "" : "." + extension
      );
      String objectKey = normalizedFolder.isBlank()
        ? String.format("%s/%s", normalizedPropertyCode, objectName)
        : String.format("%s/%s/%s", normalizedFolder, normalizedPropertyCode, objectName);

      try
      {
        PutObjectRequest request = PutObjectRequest.builder()
          .bucket(bucketName)
          .key(objectKey)
          .contentType(contentType)
          .build();

        s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
      }
      catch (IOException exception)
      {
        throw new TanteException("Unable to upload property image to S3: " + exception.getMessage());
      }

      return new StoredImage(
        objectKey,
        resolveObjectUrl(objectKey),
        originalFilename,
        contentType,
        file.getSize()
      );
    }
  }

  public void deleteFile(String objectKey)
  {
    if (objectKey == null || objectKey.isBlank())
    {
      return;
    }

    s3Client.deleteObject(DeleteObjectRequest.builder()
      .bucket(bucketName)
      .key(objectKey)
      .build());
  }

  private String resolveObjectUrl(String objectKey)
  {
    return s3Client.utilities().getUrl(builder -> builder.bucket(bucketName).key(objectKey)).toString();
  }

  private String getSafeOriginalFilename(String submittedFilename)
  {
    String originalFilename = "property-image";
    if (StringUtils.isNotBlank(submittedFilename))
    {
      originalFilename = normalizePathSegment(submittedFilename);
    }
    return originalFilename;
  }

  private String normalizePathSegment(String value)
  {
    String normalizedValue = value == null ? "" : value.trim();
    StringBuilder builder = new StringBuilder();
    for (char c : normalizedValue.toCharArray())
    {
      if (c != '/' && c != '\\')
      {
        builder.append(c);
      }
    }
    return builder.toString();
  }

  private String getFileExtension(String fileName)
  {
    if (fileName == null || fileName.isBlank())
    {
      return "";
    }

    int dotIndex = fileName.lastIndexOf('.');
    if (dotIndex < 0 || dotIndex == fileName.length() - 1)
    {
      return "";
    }

    return fileName.substring(dotIndex + 1);
  }

  public record StoredImage(
    String objectKey,
    String url,
    String fileName,
    String contentType,
    long size
  )
  {
  }
}
