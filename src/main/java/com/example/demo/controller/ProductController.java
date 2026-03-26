package com.example.demo.controller;

import com.example.demo.entity.Product;
import com.example.demo.service.CategoryService;
import com.example.demo.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final Path imageDir;

    public ProductController(ProductService productService,
                             CategoryService categoryService,
                             @Value("${app.upload.dir:uploads}") String uploadDir) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.imageDir = Paths.get(uploadDir).toAbsolutePath().normalize();

        try {
            Files.createDirectories(imageDir);
        } catch (IOException e) {
            throw new RuntimeException("Không tạo được thư mục image", e);
        }
    }

    @GetMapping
    public String productList(Model model) {
        model.addAttribute("listProduct", productService.getAll());
        return "product/products";
    }

    @GetMapping("/create")
    public String showCreate(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryService.getAll());
        return "product/create";
    }

    @PostMapping("/create")
    public String createProduct(@Valid @ModelAttribute("product") Product product,
                                BindingResult result,
                                @RequestParam(value = "category.id", required = false) Long categoryId,
                                @RequestParam("imageFile") MultipartFile imageFile,
                                Model model) {
        if (categoryId == null) {
            result.rejectValue("category", "error.product", "Danh mục không được để trống");
        }

        if (imageFile.isEmpty()) {
            result.rejectValue("image", "error.product", "Ảnh không được để trống");
        }

        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAll());
            return "product/create";
        }

        if (categoryService.get(categoryId).isEmpty()) {
            result.rejectValue("category", "error.product", "Danh mục không hợp lệ");
            model.addAttribute("categories", categoryService.getAll());
            return "product/create";
        }
        categoryService.get(categoryId).ifPresent(product::setCategory);

        String contentType = imageFile.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            result.rejectValue("image", "error.product", "Tệp không phải ảnh");
            model.addAttribute("categories", categoryService.getAll());
            return "product/create";
        }

        String ext = imageFile.getOriginalFilename() != null && imageFile.getOriginalFilename().contains(".")
            ? imageFile.getOriginalFilename().substring(imageFile.getOriginalFilename().lastIndexOf('.'))
            : "";
        String filename = UUID.randomUUID() + ext;
        Path targetPath = imageDir.resolve(filename);
        try {
            imageFile.transferTo(targetPath);
            product.setImage(filename);
        } catch (IOException e) {
            throw new RuntimeException("Lưu ảnh thất bại", e);
        }

        productService.save(product);
        return "redirect:/products";
    }

    @GetMapping("/edit/{id}")
    public String showEdit(@PathVariable("id") Long id, Model model) {
        productService.get(id).ifPresentOrElse(product -> {
            model.addAttribute("product", product);
        }, () -> {
            model.addAttribute("product", new Product());
        });
        model.addAttribute("categories", categoryService.getAll());
        return "product/edit";
    }

    @PostMapping("/edit")
    public String editProduct(@Valid @ModelAttribute("product") Product product,
                              BindingResult result,
                              @RequestParam(value = "category.id", required = false) Long categoryId,
                              @RequestParam("imageFile") MultipartFile imageFile,
                              Model model) {
        if (categoryId == null) {
            result.rejectValue("category", "error.product", "Danh mục không được để trống");
        }

        if (result.hasErrors()) {
            model.addAttribute("categories", categoryService.getAll());
            return "product/edit";
        }

        if (categoryService.get(categoryId).isEmpty()) {
            result.rejectValue("category", "error.product", "Danh mục không hợp lệ");
            model.addAttribute("categories", categoryService.getAll());
            return "product/edit";
        }
        categoryService.get(categoryId).ifPresent(product::setCategory);

        if (!imageFile.isEmpty()) {
            String contentType = imageFile.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                result.rejectValue("image", "error.product", "Tệp không phải ảnh");
                model.addAttribute("categories", categoryService.getAll());
                return "product/edit";
            }

            String ext = imageFile.getOriginalFilename() != null && imageFile.getOriginalFilename().contains(".")
                ? imageFile.getOriginalFilename().substring(imageFile.getOriginalFilename().lastIndexOf('.'))
                : "";
            String filename = UUID.randomUUID() + ext;
            Path targetPath = imageDir.resolve(filename);
            try {
                imageFile.transferTo(targetPath);
                product.setImage(filename);
            } catch (IOException e) {
                throw new RuntimeException("Lưu ảnh thất bại", e);
            }
        }

        productService.save(product);
        return "redirect:/products";
    }

    @PostMapping("/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id) {
        productService.delete(id);
        return "redirect:/products";
    }
}