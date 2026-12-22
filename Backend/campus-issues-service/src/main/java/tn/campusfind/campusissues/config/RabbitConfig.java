package tn.campusfind.campusissues.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

	public static final String DEFAULT_EXCHANGE = "issues.events";
	public static final String NOTIFICATION_QUEUE = "notifications.queue";
	public static final String BINDING_KEY = "issues.#";

	@Bean
	public TopicExchange issuesExchange(MessagingProperties properties) {
		String exchange = (properties.exchange() == null || properties.exchange().isBlank())
				? DEFAULT_EXCHANGE
				: properties.exchange();
		return new TopicExchange(exchange, true, false);
	}

	/**
	 * Matches Notification Service (MS7) declaration exactly: durable=true, no extra arguments.
	 * MS7 handles dead-lettering manually via sendToQueue("notifications.dlq").
	 */
	@Bean
	public Queue notificationQueue() {
		return new Queue(NOTIFICATION_QUEUE, true);
	}

	@Bean
	public Binding notificationBinding(Queue notificationQueue, TopicExchange issuesExchange) {
		return BindingBuilder.bind(notificationQueue).to(issuesExchange).with(BINDING_KEY);
	}

	@Bean
	public MessageConverter jacksonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}

	@Bean
	public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
			MessageConverter jacksonMessageConverter) {
		RabbitTemplate template = new RabbitTemplate(connectionFactory);
		template.setMessageConverter(jacksonMessageConverter);
		return template;
	}

	@Bean
	public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
		RabbitAdmin admin = new RabbitAdmin(connectionFactory);
		admin.setIgnoreDeclarationExceptions(true);
		return admin;
	}
}
