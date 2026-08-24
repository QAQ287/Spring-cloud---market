package com.maket.common.exception;

import com.maket.common.result.R;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * 全局异常处理器
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public R<?> handleBizException(BizException e) {
        log.warn("业务异常: {}", e.getMessage());
        return R.fail(e.getCode(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<?> handleValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldError() != null
                ? e.getBindingResult().getFieldError().getDefaultMessage()
                : "参数校验失败";
        log.warn("参数校验异常: {}", message);
        return R.fail(400, message);
    }

    @ExceptionHandler(BindException.class)
    public R<?> handleBindException(BindException e) {
        String message = e.getFieldError() != null
                ? e.getFieldError().getDefaultMessage()
                : "参数绑定失败";
        log.warn("参数绑定异常: {}", message);
        return R.fail(400, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public R<?> handleConstraintViolation(ConstraintViolationException e) {
        log.warn("约束校验异常: {}", e.getMessage());
        return R.fail(400, e.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public R<?> handleIllegalArgument(IllegalArgumentException e) {
        log.warn("非法参数: {}", e.getMessage());
        return R.fail(400, e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public R<?> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        log.warn("文件大小超出限制: {}", e.getMessage());
        long maxSize = e.getMaxUploadSize();
        String sizeStr = maxSize < 1024 * 1024 ? (maxSize / 1024) + "KB" : (maxSize / 1024 / 1024) + "MB";
        return R.fail(400, "文件大小超出限制，最大允许: " + sizeStr);
    }

    @ExceptionHandler(MultipartException.class)
    public R<?> handleMultipartException(MultipartException e) {
        log.warn("文件上传请求解析失败: {}", e.getMessage());
        return R.fail(400, "文件上传请求无效，请检查文件格式");
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public R<?> handleMissingPart(MissingServletRequestPartException e) {
        log.warn("缺少文件参数: {}", e.getMessage());
        return R.fail(400, "请选择要上传的文件");
    }

    @ExceptionHandler(FileUploadException.class)
    public R<?> handleFileUploadException(FileUploadException e) {
        log.warn("文件上传异常: {}", e.getMessage());
        return R.fail(400, e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e) {
        // Sentinel 限流/降级异常（不依赖 Sentinel API，通过类名字符串判断，兼容未引入 Sentinel 的场景）
        String className = e.getClass().getName();
        if (className.startsWith("com.alibaba.csp.sentinel")) {
            log.warn("Sentinel 限流降级: {}", e.getClass().getSimpleName());
            // FlowException → 限流；DegradeException → 熔断降级；ParamFlowException → 热点参数限流
            if (className.contains("Degrade")) {
                return R.fail(503, "服务暂时不可用，系统已熔断保护，请稍后重试");
            }
            return R.fail(429, "当前访问人数过多，请稍后再试");
        }
        log.error("系统异常: ", e);
        // 开发阶段返回真实错误信息，方便排查
        String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        return R.fail(500, "系统繁忙: " + detail);
    }
}
