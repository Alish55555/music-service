package zhang.music.config;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import zhang.music.interceptor.JwtTokenAdminInterceptor;
import zhang.music.interceptor.JwtTokenUserInterceptor;

import java.io.File;
import java.util.List;

/**
 * Web 配置类 - 跨域配置 + 拦截器注册 + 静态资源映射
 */
@Configuration
@Slf4j
public class WebMvcConfiguration implements WebMvcConfigurer {

    @Autowired
    private JwtTokenUserInterceptor jwtTokenUserInterceptor;
    
    @Autowired
    private JwtTokenAdminInterceptor jwtTokenAdminInterceptor;
    
    @Autowired
    private MappingJackson2HttpMessageConverter mappingJackson2HttpMessageConverter;

    /**
     * 配置跨域过滤器
     */
    @Bean
    public CorsFilter corsFilter() {
        log.info("配置跨域过滤器...");
        CorsConfiguration config = new CorsConfiguration();
        // 允许所有域名进行跨域调用
        config.addAllowedOriginPattern("*");
        // 允许跨域发送 cookie
        config.setAllowCredentials(true);
        // 允许所有请求头跨域
        config.addAllowedHeader("*");
        // 允许所有请求方法跨域调用
        config.addAllowedMethod("*");
        
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    /**
     * 注册自定义拦截器
     *
     * @param registry
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("开始注册自定义拦截器...");
        
        // 用户端拦截器
        registry.addInterceptor(jwtTokenUserInterceptor)
                .addPathPatterns("/user/**")
                .excludePathPatterns(
                    "/user/user/login",              // 用户登录
                    "/user/user/register",           // 用户注册
                    "/user/user/send-code",          // 发送邮箱验证码
                    "/user/user/verify-code",        // 验证邮箱验证码
                    "/user/user/reset-password",     // 重置密码
                    "/user/user/login-by-code",      // 邮箱验证码登录
                    "/user/carousel/list/active",    // 轮播图列表（公开）
                    "/user/song/top20",              // 热门歌曲 Top20（公开）
                    "/user/playlist/top20",          // 热门歌单 Top20（公开）
                    "/user/playlist/detail/{id}" ,   // 歌单详情（公开）
                    "/user/artist/list"  ,           // 歌手列表（公开）
                    "/user/song/artist/**",          // 根据歌手查询歌曲，公开
                    "/user/song/chart"   ,            // 排行榜查询（公开）
                    "/user/category/list/playlist"    //根据分类查询歌单，公开
                );
        
        // 管理端拦截器（需要管理员权限）
        registry.addInterceptor(jwtTokenAdminInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns(
                    "/admin/user/login",              // 管理员登录
                    "/admin/region/list",             // 地区列表（公开）
                    "/admin/file/upload/image",       // 图片上传（用户端上传头像）
                    "/admin/file/upload/music",       // 音乐上传（用户端上传音乐）
                    "/admin/file/upload/lyric" ,       // 歌词上传（用户端上传歌词）
                    "/admin/category/list/playlist"    // 歌单分类，公开
                );
    }

    /**
     * 配置静态资源映射
     * 防止 API 请求被当作静态资源处理
     *
     * @param registry
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        log.info("开始配置静态资源映射...");
        
        // 获取项目根目录
        String projectPath = System.getProperty("user.dir");
        String uploadPath = projectPath + File.separator + "upload" + File.separator;
        
        // 配置上传文件的访问路径
        registry.addResourceHandler("/upload/**")
                .addResourceLocations("file:" + uploadPath);
    }
}
