package app.product.demo_session07.controller;

import app.product.demo_session07.model.entity.Food;
import app.product.demo_session07.service.DishService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.File;
import java.util.List;
import java.util.UUID;

/**
 * DishController - Quản lý Menu Món Ăn
 * 
 * Các API:
 * - GET /merchant/dish/add: Hiển thị form thêm
 * - POST /merchant/dish/add: Xử lý upload + validation + redirect detail
 * - GET /merchant/dish/detail/{id}: Hiển thị chi tiết Food
 * - GET /merchant/dish/edit: Form sửa
 * - GET /merchant/dish/search: Trang tìm kiếm
 * 
 * Bài 4 - Nâng cấp:
 * - Tránh ghi đè file: tên = [UUID]_[timestamp]_[tên_gốc]
 * - Giới hạn 2MB file
 * - Redirect sang detail page sau khi thêm thành công
 */
@Controller
@RequestMapping("/merchant/dish")
public class DishController {

    @Autowired
    private DishService dishService;

    // Thư mục lưu file upload
    private static final String UPLOAD_DIR = "C:/RikkeiFood_Temp/";
    
    // Các định dạng file được phép
    private static final String[] ALLOWED_EXTENSIONS = {"jpg", "jpeg", "png"};

    /**
     * @ModelAttribute method-level
     * Tự động được gọi TRƯỚC mọi handler method
     * Thêm categories vào model cho tất cả views
     */
    @ModelAttribute("categories")
    public List<String> populateCategories() {
        return dishService.getAllCategories();
    }

    // ============ ADD FOOD ============

    @GetMapping("/add")
    public String showAddForm() {
        return "dish-add";
    }

    /**
     * POST /merchant/dish/add
     * Xử lý form thêm món ăn mới
     * 
     * Quy trình:
     * 1. Validation file (không rỗng, định dạng, kích thước)
     * 2. Validation dữ liệu (price >= 0)
     * 3. Tạo tên file duy nhất tránh ghi đè
     * 4. Lưu file vào C:/RikkeiFood_Temp/
     * 5. Tạo Food object
     * 6. Thêm vào dishService
     * 7. Redirect sang trang chi tiết
     */
    @PostMapping("/add")
    public String addFood(
            @RequestParam("name") String name,
            @RequestParam("category") String category,
            @RequestParam("price") Double price,
            @RequestParam("description") String description,
            @RequestParam("image") MultipartFile imageFile,
            RedirectAttributes redirectAttributes) {
        
        // Validation 1: Kiểm tra file không được rỗng
        if (imageFile.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng chọn ảnh");
            return "redirect:/merchant/dish/add";
        }

        // Validation 2: Kiểm tra phần mở rộng file
        String originalFilename = imageFile.getOriginalFilename();
        if (!isValidFileExtension(originalFilename)) {
            redirectAttributes.addFlashAttribute("error", "Định dạng ảnh không hợp lệ. Chỉ chấp nhận: jpg, jpeg, png");
            return "redirect:/merchant/dish/add";
        }

        // Validation 3: Kiểm tra giá tiền >= 0
        if (price < 0) {
            redirectAttributes.addFlashAttribute("error", "Giá tiền phải >= 0");
            return "redirect:/merchant/dish/add";
        }

        // Tạo tên file duy nhất tránh ghi đè
        String uniqueFileName = generateUniqueFileName(originalFilename);
        String filePath = UPLOAD_DIR + uniqueFileName;
        
        try {
            // Tạo thư mục nếu không tồn tại
            File uploadDir = new File(UPLOAD_DIR);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }

            // Lưu file vào disk
            File destFile = new File(filePath);
            imageFile.transferTo(destFile);

            // Tạo URL cho ảnh (để sử dụng trong img src)
            // Chuyển đổi từ filePath (C:/RikkeiFood_Temp/...) thành URL (/uploaded/...)
            String imageUrl = "/uploaded/" + uniqueFileName;

            // Tạo đối tượng Food với URL thay vì file path
            Food food = new Food(name, category, price, description, imageUrl);

            // Thêm Food vào service
            dishService.addFood(food);

            // In thông tin ra console
            System.out.println("=== THÊM FOOD THÀNH CÔNG ===");
            System.out.println(food);
            System.out.println("Tệp được lưu tại: " + filePath);
            System.out.println("URL ảnh: " + imageUrl);
            System.out.println("Tổng số Food: " + dishService.getFoodCount());
            System.out.println("=============================");

            // Redirect sang trang chi tiết với thông báo thành công
            redirectAttributes.addFlashAttribute("success", "Thêm Food thành công!");
            return "redirect:/merchant/dish/detail/" + food.getId();

        } catch (Exception e) {
            System.err.println("Lỗi khi lưu file: " + e.getMessage());
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("error", "Lỗi khi lưu file: " + e.getMessage());
            return "redirect:/merchant/dish/add";
        }
    }

    // ============ DETAIL FOOD ============

    /**
     * GET /merchant/dish/detail/{id}
     * Hiển thị trang chi tiết món ăn
     * 
     * @param id ID của Food
     * @param model Model để truyền dữ liệu sang view
     * @return Trang chi tiết food-detail.html
     */
    @GetMapping("/detail/{id}")
    public String showFoodDetail(@PathVariable("id") Long id, Model model) {
        Food food = dishService.getFoodById(id);
        
        if (food == null) {
            return "redirect:/merchant/dish/add";
        }
        
        model.addAttribute("food", food);
        return "food-detail";
    }

    // ============ EDIT FOOD ============

    @GetMapping("/edit")
    public String showEditForm() {
        return "dish-edit";
    }

    // ============ SEARCH FOOD ============

    @GetMapping("/search")
    public String showSearchPage() {
        return "dish-search";
    }

    // ============ HELPER METHODS ============

    /**
     * Sinh tên file duy nhất tránh ghi đè
     * Format: [UUID]_[timestamp]_[original_filename]
     * 
     * Ví dụ: a1b2c3d4_1692619200000_pho.jpg
     * 
     * @param originalFilename Tên file gốc
     * @return Tên file duy nhất
     */
    private String generateUniqueFileName(String originalFilename) {
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        long timestamp = System.currentTimeMillis();
        return uuid + "_" + timestamp + "_" + originalFilename;
    }

    /**
     * Kiểm tra xem file có định dạng hợp lệ không (chỉ chấp nhận ảnh)
     * @param filename Tên file
     * @return true nếu hợp lệ, false nếu không
     */
    private boolean isValidFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return false;
        }

        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        
        for (String allowed : ALLOWED_EXTENSIONS) {
            if (extension.equals(allowed)) {
                return true;
            }
        }
        return false;
    }
}
