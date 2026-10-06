package cn.jfspeed.excel.handler;

import java.lang.reflect.Field;

import org.apache.poi.ss.usermodel.Cell;

import cn.idev.excel.metadata.Head;
import cn.idev.excel.metadata.data.WriteCellData;
import cn.idev.excel.write.handler.CellWriteHandler;
import cn.idev.excel.write.metadata.holder.WriteSheetHolder;
import cn.idev.excel.write.metadata.holder.WriteTableHolder;
import cn.jfspeed.common.core.annotation.SensitiveMask;
import cn.jfspeed.common.core.util.SensitiveMaskProcessor;

/**
 * Excel 导出时识别 {@link SensitiveMask} 注解并进行字段脱敏。
 *
 * @author jffast
 */
public class SensitiveMaskCellWriteHandler implements CellWriteHandler {

    @Override
    public void afterCellDataConverted(WriteSheetHolder writeSheetHolder, WriteTableHolder writeTableHolder,
                                       WriteCellData<?> cellData, Cell cell, Head head,
                                       Integer relativeRowIndex, Boolean isHead) {
        if (isHead || cellData == null || head == null) {
            return;
        }

        Field field = head.getField();
        if (field == null) {
            return;
        }

        SensitiveMask annotation = field.getAnnotation(SensitiveMask.class);
        if (annotation == null) {
            return;
        }

        Object data = cellData.getData();
        if (data instanceof String) {
            String masked = SensitiveMaskProcessor.mask((String) data, annotation);
            @SuppressWarnings("unchecked")
            WriteCellData<Object> rawCellData = (WriteCellData<Object>) cellData;
            rawCellData.setData(masked);
        }
    }
}
