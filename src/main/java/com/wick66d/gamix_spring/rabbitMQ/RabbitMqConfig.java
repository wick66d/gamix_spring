package com.wick66d.gamix_spring.rabbitMQ;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMqConfig {
    public static final String EXCHANGE = "gamix.exchange";

    public static final String LISTING_CREATED_QUEUE = "search.listing-created";
    public static final String LISTING_CREATED_KEY = "listing.created";

    public static final String LISTING_UPDATED_KEY = "listing.updated";
    public static final String LISTING_UPDATED_QUEUE = "search.listing-updated";

    public static final String LISTING_DELETED_KEY = "listing.deleted";
    public static final String LISTING_DELETED_QUEUE = "search.listing-deleted";

    @Bean
    public TopicExchange gamixExchange(){
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue listingCreatedQueue(){
        return QueueBuilder.durable(LISTING_CREATED_QUEUE).build();
    }

    @Bean
    public Queue listingUpdatedQueue() { return QueueBuilder.durable(LISTING_UPDATED_QUEUE).build(); }

    @Bean
    public Queue listingDeletedQueue() { return QueueBuilder.durable(LISTING_DELETED_QUEUE).build(); }

    @Bean
    public Binding listingCreatedBinding(){
        return BindingBuilder
                .bind(listingCreatedQueue())
                .to(gamixExchange())
                .with(LISTING_CREATED_KEY);
    }

    @Bean
    public Binding listingUpdatedBinding(){
        return BindingBuilder.bind(listingUpdatedQueue())
                .to(gamixExchange())
                .with(LISTING_UPDATED_KEY);
    }

    @Bean
    public Binding listingDeletedBinding(){
        return BindingBuilder.bind(listingDeletedQueue())
                .to(gamixExchange())
                .with(LISTING_DELETED_KEY);
    }
    @Bean
    public JacksonJsonMessageConverter jsonMessageConverter(){
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         JacksonJsonMessageConverter converter)
    {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(converter);
        return template;
    }

}
