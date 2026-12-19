package com.alphawash.converter;

import com.alphawash.dto.BrandWithModelDto;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BrandWithModelConverter {

    public static BrandWithModelDto map(List<Object[]> rows) {
        if (rows == null || rows.isEmpty()) {
            return null;
        }

        // Tất cả các hàng đều có cùng brandId và brandName
        Object[] firstRow = rows.get(0);
        validateRow(firstRow);
        String brandCode = text(firstRow[3]);
        String brandName = text(firstRow[4]);

        List<BrandWithModelDto.Model> models = new ArrayList<>();

        for (Object[] row : rows) {
            validateRow(row);
            BrandWithModelDto.Model model = BrandWithModelDto.Model.builder()
                    .code(text(row[0]))
                    .modelName(text(row[1]))
                    .size(text(row[2]))
                    .build();
            models.add(model);
        }

        return BrandWithModelDto.builder()
                .code(brandCode)
                .brandName(brandName)
                .models(models)
                .build();
    }

    public static List<BrandWithModelDto> mapList(List<Object[]> rows) {
        Map<String, BrandWithModelDto> brandMap = new LinkedHashMap<>();

        if (rows == null || rows.isEmpty()) {
            return List.of();
        }

        for (Object[] row : rows) {
            validateRow(row);
            String brandCode = text(row[3]);
            String brandName = text(row[4]);

            // Tạo model
            BrandWithModelDto.Model model = BrandWithModelDto.Model.builder()
                    .code(text(row[0])) // model_code
                    .modelName(text(row[1]))
                    .size(text(row[2]))
                    .build();

            // Nếu brand chưa tồn tại trong map → tạo mới
            brandMap.computeIfAbsent(brandCode, code -> BrandWithModelDto.builder()
                            .code(code)
                            .brandName(brandName)
                            .models(new ArrayList<>())
                            .build())
                    .getModels()
                    .add(model);
        }

        return new ArrayList<>(brandMap.values());
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    private static void validateRow(Object[] row) {
        if (row == null || row.length < 5) {
            throw new IllegalArgumentException("Unexpected get_models_by_brand_code result shape");
        }
    }
}
