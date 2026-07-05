package zhang.music.context;

/**
 * 用户上下文类，用于存储当前登录用户的 ID
 */
public class BaseContext {

    // 使用 ThreadLocal 存储当前线程的用户 ID
    private static ThreadLocal<Integer> threadLocal = new ThreadLocal<>();

    /**
     * 设置当前用户 ID
     * @param userId 用户 ID
     */
    public static void setCurrentId(Integer userId) {
        threadLocal.set(userId);
    }

    /**
     * 获取当前用户 ID
     * @return 用户 ID
     */
    public static Integer getCurrentId() {
        return threadLocal.get();
    }

    /**
     * 清理当前用户 ID（请求结束后调用）
     */
    public static void removeCurrentId() {
        threadLocal.remove();
    }
}
