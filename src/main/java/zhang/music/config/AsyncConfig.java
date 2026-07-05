package zhang.music.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务线程池配置
 * 用于消息持久化等后台任务，不阻塞主流程
 */
@Configuration
@EnableAsync
public class AsyncConfig {
    
    /**
     * 消息持久化线程池
     * 核心配置说明：
     * - corePoolSize: 核心线程数，保持活跃的最小线程数
     * - maxPoolSize: 最大线程数，高并发时可扩展到的上限
     * - queueCapacity: 队列容量，超过核心线程数后的任务会进入队列等待
     * - 适用场景：IO密集型任务（数据库写入），可以设置较多的线程数
     */
    @Bean("messagePersistExecutor")
    public Executor messagePersistExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数 = CPU核心数 + 1（IO密集型可以更多）
        executor.setCorePoolSize(8);
        // 最大线程数 = CPU核心数 * 2
        executor.setMaxPoolSize(16);
        // 队列容量：积压消息上限
        executor.setQueueCapacity(500);
        // 线程名前缀，便于日志追踪
        executor.setThreadNamePrefix("msg-persist-");
        // 拒绝策略：队列满时由调用线程执行（保证不丢消息）
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 等待所有任务完成后关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 关闭等待时间（秒）
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
