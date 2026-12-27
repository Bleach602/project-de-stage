package IFFPO_Web_Platform.pdf.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

@Configuration
@EnableAsync
public class PdfAsyncConfig {

    @Bean(name = "pdfGenerationExecutor")
    public Executor pdfGenerationExecutor(
            @Value("${app.pdf.async.core-pool-size:1}") int corePoolSize,
            @Value("${app.pdf.async.max-pool-size:1}") int maxPoolSize,
            @Value("${app.pdf.async.queue-capacity:9}") int queueCapacity,
            @Value("${app.pdf.async.await-termination-seconds:30}") int awaitTerminationSeconds) {

        if (corePoolSize < 1 || maxPoolSize < corePoolSize || queueCapacity < 0
                || awaitTerminationSeconds < 0) {
            throw new IllegalStateException("Configuration du traitement PDF invalide.");
        }

        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("pdf-fiche-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(awaitTerminationSeconds);
        return executor;
    }
}
