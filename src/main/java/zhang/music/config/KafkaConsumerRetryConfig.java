package zhang.music.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Kafka 消费者重试配置
 */
@Slf4j
@Configuration
public class KafkaConsumerRetryConfig {

    @Value("${kafka.listener.retry.backoff.interval:1000}")
    private long retryInterval;

    @Value("${kafka.listener.retry.max-attempts:3}")
    private long maxAttempts;

    /**
     * 配置默认错误处理器
     * 当消息处理失败时，自动重试并发送到死信队列
     * 关键：配置 setCommitRecovered(true) 确保在 manual_immediate 模式下也能提交 offset
     */
    @Bean
    public DefaultErrorHandler errorHandler(DeadLetterPublishingRecoverer recoverer) {
        // 使用 YAML 配置的重试间隔和次数
        FixedBackOff backOff = new FixedBackOff(retryInterval, maxAttempts);
        
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(recoverer, backOff);
        
        // ✅ 关键配置：重试失败后自动提交 offset（即使 manual_immediate 模式）
        errorHandler.setCommitRecovered(true);
        
        // 添加需要忽略的异常（这些异常不会触发重试）
        errorHandler.addNotRetryableExceptions(
            IllegalArgumentException.class,  // 参数错误，重试也没用
            NullPointerException.class       // 空指针，代码bug
        );
        
        return errorHandler;
    }
    
    /**
     * 配置死信队列发布器
     * 将重试失败的消息发送到 DLT Topic
     */
    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            org.springframework.kafka.core.KafkaTemplate<Object, Object> kafkaTemplate) {
        return new DeadLetterPublishingRecoverer(kafkaTemplate,
            (record, exception) -> {
                // 死信队列 Topic 命名规则：原Topic.DLT
                log.warn("消息处理失败，准备发送到死信队列: topic={}, partition={}, offset={}, error={}",
                    record.topic(), record.partition(), record.offset(), exception.getMessage());
                return new org.apache.kafka.common.TopicPartition(record.topic() + ".DLT", record.partition());
            });
    }
}
