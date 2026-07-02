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

    public static final String LISTING_CREATED_KEY = "listing.created";
    public static final String LISTING_CREATED_QUEUE = "search.listing-created";
    public static final String LISTING_UPDATED_KEY = "listing.updated";
    public static final String LISTING_UPDATED_QUEUE = "search.listing-updated";
    public static final String LISTING_DELETED_KEY = "listing.deleted";
    public static final String LISTING_DELETED_QUEUE = "search.listing-deleted";

    public static final String CATEGORY_CREATED_KEY = "category.created";
    public static final String CATEGORY_CREATED_QUEUE = "search.category-created";
    public static final String CATEGORY_UPDATED_KEY = "category.updated";
    public static final String CATEGORY_UPDATED_QUEUE = "search.category-updated";
    public static final String CATEGORY_DELETED_KEY = "category.deleted";
    public static final String CATEGORY_DELETED_QUEUE = "search.category-deleted";

    public static final String PLATFORM_CREATED_KEY = "platform.created";
    public static final String PLATFORM_CREATED_QUEUE = "search.platform-created";
    public static final String PLATFORM_UPDATED_KEY = "platform.updated";
    public static final String PLATFORM_UPDATED_QUEUE = "search.platform-updated";
    public static final String PLATFORM_DELETED_KEY = "platform.deleted";
    public static final String PLATFORM_DELETED_QUEUE = "search.platform-deleted";

    public static final String REGION_CREATED_KEY = "region.created";
    public static final String REGION_CREATED_QUEUE = "search.region-created";
    public static final String REGION_UPDATED_KEY = "region.updated";
    public static final String REGION_UPDATED_QUEUE = "search.region-updated";
    public static final String REGION_DELETED_KEY = "region.deleted";
    public static final String REGION_DELETED_QUEUE = "search.region-deleted";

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
    public Queue categoryCreatedQueue() { return QueueBuilder.durable(CATEGORY_CREATED_QUEUE).build(); }
    @Bean
    public Queue categoryUpdatedQueue() { return QueueBuilder.durable(CATEGORY_UPDATED_QUEUE).build(); }
    @Bean
    public Queue categoryDeletedQueue() { return QueueBuilder.durable(CATEGORY_DELETED_QUEUE).build(); }

    @Bean
    public Queue platformCreatedQueue() { return QueueBuilder.durable(PLATFORM_CREATED_QUEUE).build(); }
    @Bean
    public Queue platformUpdatedQueue() { return QueueBuilder.durable(PLATFORM_UPDATED_QUEUE).build(); }
    @Bean
    public Queue platformDeletedQueue() { return QueueBuilder.durable(PLATFORM_DELETED_QUEUE).build(); }

    @Bean
    public Queue regionCreatedQueue() { return QueueBuilder.durable(REGION_CREATED_QUEUE).build(); }
    @Bean
    public Queue regionUpdatedQueue() { return QueueBuilder.durable(REGION_UPDATED_QUEUE).build(); }
    @Bean
    public Queue regionDeletedQueue() { return QueueBuilder.durable(REGION_DELETED_QUEUE).build(); }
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
    public Binding categoryCreatedBinding(){
        return BindingBuilder.bind(categoryCreatedQueue())
                .to(gamixExchange())
                .with(CATEGORY_CREATED_KEY);
    }

    @Bean
    public Binding categoryUpdatedBinding(){
        return BindingBuilder.bind(categoryUpdatedQueue())
                .to(gamixExchange())
                .with(CATEGORY_UPDATED_KEY);
    }

    @Bean
    public Binding categoryDeletedBinding(){
        return BindingBuilder.bind(categoryDeletedQueue())
                .to(gamixExchange())
                .with(CATEGORY_DELETED_KEY);
    }

    @Bean
    public Binding platformCreatedBinding(){
        return BindingBuilder.bind(platformCreatedQueue())
                .to(gamixExchange())
                .with(PLATFORM_CREATED_KEY);
    }

    @Bean
    public Binding platformUpdatedBinding(){
        return BindingBuilder.bind(platformUpdatedQueue())
                .to(gamixExchange())
                .with(PLATFORM_UPDATED_KEY);
    }

    @Bean
    public Binding platformDeletedBinding(){
        return BindingBuilder.bind(platformDeletedQueue())
                .to(gamixExchange())
                .with(PLATFORM_DELETED_KEY);
    }

    @Bean
    public Binding regionCreatedBinding(){
        return BindingBuilder.bind(regionCreatedQueue())
                .to(gamixExchange())
                .with(REGION_CREATED_KEY);
    }

    @Bean
    public Binding regionUpdatedBinding(){
        return BindingBuilder.bind(regionUpdatedQueue())
                .to(gamixExchange())
                .with(REGION_UPDATED_KEY);
    }

    @Bean
    public Binding regionDeletedBinding(){
        return BindingBuilder.bind(regionDeletedQueue())
                .to(gamixExchange())
                .with(REGION_DELETED_KEY);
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
