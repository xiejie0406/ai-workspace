package com.ruoyi.config;

import com.baomidou.lock.DefaultLockKeyBuilder;
import org.springframework.context.expression.MethodBasedEvaluationContext;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.ParameterNameDiscoverer;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 *	Lock4j分布式锁Key构建
 * </p>
 *
 * @author ouyangzhiming
 * @since 2021/8/13
 */
@Component
public class Lock4jKeyBuilder extends DefaultLockKeyBuilder {

	private static final ParameterNameDiscoverer NAME_DISCOVERER = new DefaultParameterNameDiscoverer();

	private static final ExpressionParser PARSER = new SpelExpressionParser();

	@Override
	protected String getSpelDefinitionKey(String[] definitionKeys, Method method, Object[] parameterValues) {
		EvaluationContext context = new MethodBasedEvaluationContext(null, method, parameterValues, NAME_DISCOVERER);
		List<String> definitionKeyList = new ArrayList<>(definitionKeys.length);
		for (String definitionKey : definitionKeys) {
			if (definitionKey != null && !definitionKey.isEmpty()) {
				String key = PARSER.parseExpression(definitionKey).getValue(context, String.class);
				definitionKeyList.add(key);
			}
		}
		definitionKeyList = definitionKeyList.stream().sorted().collect(Collectors.toList());
		return StringUtils.collectionToDelimitedString(definitionKeyList, ".", "", "");
	}
}
