package com.ruoyi.common.swaggerplus;

import com.fasterxml.classmate.ResolvedType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import io.swagger.models.ModelImpl;
import io.swagger.models.properties.*;
import lombok.SneakyThrows;
import org.springframework.stereotype.Component;
import springfox.documentation.builders.ResponseMessageBuilder;
import springfox.documentation.schema.ModelRef;
import springfox.documentation.service.ResponseMessage;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spi.service.OperationBuilderPlugin;
import springfox.documentation.spi.service.contexts.OperationContext;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Optional;
import java.util.UUID;

/**
 * 注册一个OperationBuilderPlugin
 *
 * @author lsp
 */
@Component
public class ApiResponseBodyReader implements OperationBuilderPlugin {

    /**
     * 是否支持此类DocumentationType
     *
     * @param delimiter 当前文档类型
     * @return 如果支持当前类型，则返回true
     */
    @Override
    public boolean supports(DocumentationType delimiter) {
        return true;
    }

    /**
     * 如果有需要，可对operationContext执行操作
     *
     * @param operationContext 方法上下文
     */
    @SneakyThrows
    @Override
    public void apply(OperationContext operationContext) {
        //此方法上有没有ApiResponseObject注解
        boolean apiResponseObjectHandle = false;

//        apiResponseObjectHandle = apiResponseObjectHandle(operationContext);

        //若此方法上没有ApiResponseObject注解
        if (!apiResponseObjectHandle) {
            apiResponseFields(operationContext);
        }
    }

    /**
     * 处理ApiResponseFields注解
     *
     * @param operationContext
     */
    private void apiResponseFields(OperationContext operationContext) throws Exception {
        Optional<ApiResponseFields> optional = operationContext.findAnnotation(ApiResponseFields.class);

        if (optional.isPresent() && !isVoid(operationContext)) {

            ApiResponseFields responseFields = optional.get();
            //获取原model名
            String modelName = responseFields.modelName();

            if ("".equals(modelName)) {
                modelName = getModelName(operationContext);
            }

            String typeName = operationContext.getReturnType().getTypeName();
            //请求方法名
            String name = operationContext.getName();
            String modelNameNew = String.format("%s_%s_%s", modelName, name, System.currentTimeMillis());
            String keyName = getClassNameWithoutPackage(typeName).replaceAll(modelName, modelNameNew);

            //创建两个新的model，把自己创建的model放进去
            ModelImpl model = createModel(responseFields, modelNameNew, typeName);
            ModelCache.extra_cache.put(modelNameNew, model);

            ModelImpl result2 = new ModelImpl();
            result2.setName(keyName);

            ModelCache.extra_cache.put(keyName, result2);
            result2.property("code", new IntegerProperty());
            result2.property("msg", new StringProperty());
            ArrayProperty arrayProperty = new ArrayProperty();
            RefProperty refProperty = new RefProperty();
            refProperty.setType("ref");
            refProperty.set$ref(modelNameNew);
            refProperty.setFormat("INTERNAL");
            arrayProperty.setItems(refProperty);
            result2.property("data", arrayProperty);

            //这里关键，返回哪个实体内容
            addResponseMessage(operationContext, keyName);

        }

    }

    /**
     * 获取不包含包名的类名
     * eg: com.ruoyi.common.Result<java.util.Map<java.lang.String,java.lang.Object>> 转为 Result<Map<String, Object>>
     */
    private String getClassNameWithoutPackage(String className) {
        StringBuffer classWithoutPackage = new StringBuffer();
        String[] classArry = className.split("<");
        for (int i=0; i<classArry.length; i++) {
            String name = classArry[i];
            // 非第一个类，类名前需拼一个<
            if (i > 0) {
                classWithoutPackage.append("<");
            }

            // 拼接类名
            classWithoutPackage.append(name.substring(name.lastIndexOf(".") + 1, name.length()));

            // 最后一个类，类名后需补充n-1个>
            if (i == classArry.length - 1) {
                for (int j = 0; j < i; j++) {
                    classWithoutPackage.append(">");
                }
            }
        }
        return classWithoutPackage.toString();
    }


    /**
     * 根据apiResponseObject注解生成一个ModelImpl
     *
     * @param apiResponseFields
     * @return
     */
    private ModelImpl createModel(ApiResponseFields apiResponseFields, String modelName, String typeName) throws Exception {

        ModelImpl result = new ModelImpl();
        result.setName(modelName);
        result.setTitle(modelName);

        //apiResponseObject的类型指定是object
        result.setType("object");

        String[] fields = apiResponseFields.fields();

        // 如果是dto，则需映射字段的数据类型，否则全部转为string类型
        Class modelClass = null;
        if (modelName.contains("DTO")) {
            String modelClassName = typeName.substring(typeName.lastIndexOf("<") + 1, typeName.length())
                    .replaceAll(">", "");
            modelClass = Class.forName(modelClassName);
        }

        for (String field : fields) {
            Property property = null;

            // 如果是dto，则需映射字段的数据类型
            if (modelName.contains("DTO") && null != modelClass) {
                Field declaredField = modelClass.getDeclaredField(field);
                String type = declaredField.getGenericType().getTypeName();
                if (type.contains("Long")) {
                    property = new LongProperty();
                } else if (type.contains("Integer")) {
                    property = new IntegerProperty();
                } else if (type.contains("Double") || type.contains("BigDecimal")) {
                    property = new DoubleProperty();
                } else if (type.contains("Float")) {
                    property = new FloatProperty();
                }else{
                    property = new StringProperty();
                }
                //字段说明
                boolean annotationPresent = declaredField.isAnnotationPresent(ApiModelProperty.class);
                if (annotationPresent) {
                    String value = modelClass.getDeclaredField(field).getAnnotation(ApiModelProperty.class).value();
                    property.setDescription(value);
                }
            }

            //默认转为string类型
            if (null == property) {
                property = new StringProperty();
            }
            result.property(field, property);
        }

        return result;
    }


    private boolean isVoid(OperationContext operationContext) {
        ResolvedType type = operationContext.getReturnType();

        Class<?> aClass = type.getErasedType();

        return aClass == void.class;
    }

    /**
     * 获取返回值信息的名字
     *
     * @param operationContext
     * @return
     */
    private String getModelName(OperationContext operationContext) {
        ResolvedType type = operationContext.getReturnType();

        Class<?> aClass = type.getErasedType();

        ApiModel apiModel = aClass.getAnnotation(ApiModel.class);

        String model_name = null;
        if (apiModel != null) {
            model_name = apiModel.value();
        }

        if (model_name == null || "".equals(model_name)) {
            model_name = aClass.getSimpleName();
        }


        return model_name;
    }

    /**
     * 为operationContext添加状态为200的返ResponseMessage
     *
     * @param operationContext
     * @param typeName
     */
    private void addResponseMessage(OperationContext operationContext, String typeName) {
        ResponseMessage responseMessage = new ResponseMessageBuilder()
                .code(200).responseModel(new ModelRef(typeName))
                .build();

        HashSet<ResponseMessage> responseMessages = new HashSet<>();
        responseMessages.add(responseMessage);


        operationContext.operationBuilder().responseMessages(responseMessages);
    }

    /**
     * 生成UUID
     *
     * @return
     */
    private String UUID() {
        return UUID.randomUUID().toString();
    }


}
