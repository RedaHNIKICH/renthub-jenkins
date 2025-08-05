package fr.norsys.renthub.backend.notifications.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    public static final String MAINTENANCE_REMINDER_QUEUE = "maintenance.reminders";
    public static final String MAINTENANCE_EXCHANGE = "maintenance.exchange";
    public static final String MAINTENANCE_REMINDER_ROUTING_KEY = "maintenance.reminder";

    @Bean
    public Queue maintenanceReminderQueue() {
        return new Queue(MAINTENANCE_REMINDER_QUEUE, true);
    }

    @Bean
    public TopicExchange maintenanceExchange() {
        return new TopicExchange(MAINTENANCE_EXCHANGE);
    }

    @Bean
    public Binding maintenanceReminderBinding() {
        return BindingBuilder
                .bind(maintenanceReminderQueue())
                .to(maintenanceExchange())
                .with(MAINTENANCE_REMINDER_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}