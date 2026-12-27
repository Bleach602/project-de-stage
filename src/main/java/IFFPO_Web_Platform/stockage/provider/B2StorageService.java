package IFFPO_Web_Platform.stockage.provider;

import IFFPO_Web_Platform.stockage.config.properties.B2Properties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;

@Service
@ConditionalOnExpression("'${storage.provider:B2}'.equalsIgnoreCase('B2') || '${storage.provider:}'.isBlank()")
public class B2StorageService implements StorageService {
    private final B2Properties properties;
    private final S3Client client;
    private final S3Presigner presigner;

    public B2StorageService(B2Properties properties) {
        this.properties = properties;
        if (blank(properties.getEndpoint()) || blank(properties.getRegion()) || blank(properties.getBucket())
                || blank(properties.getKeyId()) || blank(properties.getApplicationKey())) {
            throw new IllegalStateException("La configuration B2 est incomplète : vérifiez B2_ENDPOINT, B2_REGION, B2_BUCKET, B2_KEY_ID et B2_APPLICATION_KEY.");
        }
        var credentials = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.getKeyId(), properties.getApplicationKey()));
        var region = Region.of(properties.getRegion());
        var endpoint = URI.create(properties.getEndpoint());
        var s3Config = S3Configuration.builder().pathStyleAccessEnabled(true).build();
        ClientOverrideConfiguration clientTimeouts = ClientOverrideConfiguration.builder()
                .apiCallTimeout(Duration.ofSeconds(90))
                .apiCallAttemptTimeout(Duration.ofSeconds(30))
                .build();
        this.client = S3Client.builder().endpointOverride(endpoint).region(region)
                .credentialsProvider(credentials).serviceConfiguration(s3Config)
                .overrideConfiguration(clientTimeouts).build();
        this.presigner = S3Presigner.builder().endpointOverride(endpoint).region(region)
                .credentialsProvider(credentials).serviceConfiguration(s3Config).build();
    }

    @Override
    public String store(byte[] content, String key, String contentType) {
        client.putObject(PutObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key))
                .contentType(contentType == null ? "application/octet-stream" : contentType).build(),
                RequestBody.fromBytes(content));
        return key;
    }

    @Override
    public String store(Path content, String key, String contentType) {
        if (content == null || !java.nio.file.Files.isRegularFile(content))
            throw new IllegalArgumentException("Le fichier à stocker est introuvable.");
        client.putObject(PutObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key))
                .contentType(contentType == null ? "application/octet-stream" : contentType).build(),
                RequestBody.fromFile(content));
        return key;
    }

    @Override
    public byte[] read(String key) {
        return client.getObjectAsBytes(GetObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key)).build()).asByteArray();
    }

    @Override
    public void delete(String key) {
        client.deleteObject(DeleteObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key)).build());
    }

    @Override
    public String publicUrl(String key) {
        String base = properties.getPublicBaseUrl();
        if (blank(base)) throw new IllegalStateException("B2_PUBLIC_BASE_URL doit être configurée pour les fichiers publics.");
        return base.replaceAll("/+$", "") + "/" + validateKey(key);
    }

    @Override
    public String presignedUrl(String key, Duration validity) {
        var request = GetObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key)).build();
        var presign = GetObjectPresignRequest.builder().signatureDuration(validity).getObjectRequest(request).build();
        return presigner.presignGetObject(presign).url().toString();
    }

    @Override
    public String presignedUrl(String key, Duration validity, String responseContentDisposition) {
        var request = GetObjectRequest.builder().bucket(properties.getBucket()).key(validateKey(key))
                .responseContentDisposition(responseContentDisposition).build();
        var presign = GetObjectPresignRequest.builder().signatureDuration(validity).getObjectRequest(request).build();
        return presigner.presignGetObject(presign).url().toString();
    }

    private static String validateKey(String key) {
        if (blank(key) || key.startsWith("/") || key.contains("\\") || key.contains(".."))
            throw new IllegalArgumentException("Clé de stockage invalide.");
        return key;
    }
    private static boolean blank(String value) { return value == null || value.isBlank(); }
}
