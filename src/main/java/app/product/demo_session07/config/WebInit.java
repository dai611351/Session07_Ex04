package app.product.demo_session07.config;

import jakarta.servlet.MultipartConfigElement;
import jakarta.servlet.ServletRegistration;
import org.jspecify.annotations.Nullable;
import org.springframework.web.servlet.support.AbstractAnnotationConfigDispatcherServletInitializer;

/**
 * WebInit: Khởi tạo DispatcherServlet và cấu hình Multipart Upload
 * 
 * Cấu hình Upload File (Bài 4 - Nâng cấp):
 * - TMP_FILE: Thư mục tạm (để trống = system temp)
 * - MAX_FILE_SIZE: Tối đa 2MB cho mỗi file
 * - MAX_REQUEST_SIZE: Tối đa 2MB cho toàn bộ request
 * - FILE_SIZE_THRESHOLD: 1MB - buffering trước khi viết disk
 * 
 * Lý do giới hạn 2MB:
 * - Tránh ghi đè file: tên file = [timestamp]_[UUID]_[name]
 * - Hiệu suất: file nhỏ hơn = upload nhanh hơn
 * - Lưu trữ: server local memory giới hạn
 */
public class WebInit extends AbstractAnnotationConfigDispatcherServletInitializer {
    
    // Thư mục tạm (để trống = sử dụng system default)
    private final String TMP_FILE = "";
    
    // Tối đa 2MB cho mỗi file (nâng cấp: trước là 5MB)
    private final long MAX_FILE_SIZE = 2 * 1024 * 1024L;
    
    // Tối đa 2MB cho toàn bộ request (nâng cấp: trước là 10MB)
    private final long MAX_REQUEST_SIZE = 2 * 1024 * 1024L;
    
    // Threshold: 1MB (nếu file > 1MB sẽ buffering trước khi viết disk)
    private final Integer FILE_SIZE_THRESHOLD = 1 * 1024 * 1024;
    
    @Override
    protected Class<?> @Nullable [] getRootConfigClasses() {
        return new Class[0];
    }

    @Override
    protected Class<?> @Nullable [] getServletConfigClasses() {
        return new Class[]{WebConfig.class};
    }

    @Override
    protected String[] getServletMappings() {
        return new String[]{"/"};
    }

    @Override
    protected void customizeRegistration(ServletRegistration.Dynamic registration) {
        registration.setMultipartConfig(
            new MultipartConfigElement(TMP_FILE, MAX_FILE_SIZE, MAX_REQUEST_SIZE, FILE_SIZE_THRESHOLD)
        );
    }
}
