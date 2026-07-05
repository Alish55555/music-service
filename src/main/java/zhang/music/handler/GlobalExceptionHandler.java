package zhang.music.handler;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import zhang.music.pojo.vo.Result;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理运行时异常（包括业务异常）
     * @param e 异常对象
     * @return 统一响应结果
     */
    @ExceptionHandler(RuntimeException.class)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        // 记录日志（可选）
        System.err.println("业务异常：" + e.getMessage());
        
        // 返回友好的错误信息给前端
        return Result.error(e.getMessage());
    }

    /**
     * 处理其他未知异常
     * @param e 异常对象
     * @return 统一响应结果
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        // 记录日志
        System.err.println("系统异常：" + e.getMessage());
        e.printStackTrace();
        
        // 返回友好的错误信息给前端
        return Result.error("系统繁忙，请稍后再试");
    }
}
