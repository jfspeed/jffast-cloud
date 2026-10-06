package cn.jfspeed.web.config.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.BeanProperty;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.ContextualSerializer;
import cn.jfspeed.common.core.annotation.SensitiveMask;
import cn.jfspeed.common.core.util.SensitiveMaskProcessor;

import java.io.IOException;

/**
 * @author jffast
 */
public class SensitiveMaskSerializer extends JsonSerializer<String> implements ContextualSerializer {

    private SensitiveMask.MaskType maskType = SensitiveMask.MaskType.MIDDLE_MASK;
    private int prefixKeep = 1;
    private int suffixKeep = 1;
    private int maskLength = 0;

    public SensitiveMaskSerializer() {
    }

    public SensitiveMaskSerializer(SensitiveMask.MaskType maskType, int prefixKeep, int suffixKeep, int maskLength) {
        this.maskType = maskType;
        this.prefixKeep = prefixKeep;
        this.suffixKeep = suffixKeep;
        this.maskLength = maskLength;
    }

    @Override
    public void serialize(String value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
        if (value == null || value.isEmpty()) {
            gen.writeString(value);
            return;
        }
        SensitiveMask annotation = new SensitiveMask() {
            @Override
            public Class<SensitiveMask> annotationType() {
                return SensitiveMask.class;
            }

            @Override
            public MaskType type() {
                return maskType;
            }

            @Override
            public int prefixKeep() {
                return prefixKeep;
            }

            @Override
            public int suffixKeep() {
                return suffixKeep;
            }

            @Override
            public int maskLength() {
                return maskLength;
            }
        };
        gen.writeString(SensitiveMaskProcessor.mask(value, annotation));
    }

    @Override
    public JsonSerializer<?> createContextual(SerializerProvider prov, BeanProperty property) {
        if (property != null) {
            SensitiveMask annotation = property.getAnnotation(SensitiveMask.class);
            if (annotation != null) {
                return new SensitiveMaskSerializer(annotation.type(), annotation.prefixKeep(), annotation.suffixKeep(), annotation.maskLength());
            }
        }
        return null;
    }
}
