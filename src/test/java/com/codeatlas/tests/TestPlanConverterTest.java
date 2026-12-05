package com.codeatlas.tests;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.converter.BeanOutputConverter;

import com.codeatlas.tests.dto.TestPlan;

class TestPlanConverterTest {

    @Test
    void convertsJsonToTestPlan() {
        BeanOutputConverter<TestPlan> converter = new BeanOutputConverter<>(TestPlan.class);

        String json = """
                {
                  "framework": "JUnit 5 + Mockito",
                  "targetClass": "com.example.PriceCalculator",
                  "targetMethod": "applyDiscount",
                  "cases": [
                    {
                      "name": "applies percentage discount",
                      "scenario": "price=100, rate=0.2",
                      "mocks": [],
                      "assertions": ["result == 80"]
                    }
                  ],
                  "code": "class PriceCalculatorTest {}"
                }
                """;

        TestPlan plan = converter.convert(json);

        assertThat(plan.framework()).isEqualTo("JUnit 5 + Mockito");
        assertThat(plan.targetClass()).isEqualTo("com.example.PriceCalculator");
        assertThat(plan.targetMethod()).isEqualTo("applyDiscount");
        assertThat(plan.cases()).hasSize(1);
        assertThat(plan.cases().get(0).name()).isEqualTo("applies percentage discount");
        assertThat(plan.cases().get(0).assertions()).containsExactly("result == 80");
        assertThat(plan.code()).isEqualTo("class PriceCalculatorTest {}");
    }

    @Test
    void exposesFormatInstructions() {
        BeanOutputConverter<TestPlan> converter = new BeanOutputConverter<>(TestPlan.class);

        assertThat(converter.getFormat()).isNotBlank();
    }
}
