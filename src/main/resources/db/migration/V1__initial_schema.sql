-- Dumped from database version 17.10 (Debian 17.10-1.pgdg13+1)
-- Dumped by pg_dump version 17.10 (Debian 17.10-1.pgdg13+1)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET transaction_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: category; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.category (
                                 id bigint NOT NULL,
                                 category_type character varying(255),
                                 name character varying(255),
                                 product_id bigint,
                                 CONSTRAINT category_category_type_check CHECK (((category_type)::text = ANY ((ARRAY['CURRENCY'::character varying, 'ACCOUNT'::character varying, 'ITEMS'::character varying, 'SERVICE'::character varying, 'TOPUPS'::character varying, 'GAMES'::character varying, 'SOFTWARE'::character varying, 'GIFTCARDS'::character varying, 'COURSES'::character varying, 'SUBSCRIPTIONS'::character varying])::text[])))
);


--
-- Name: category_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.category_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;



--
-- Name: listing; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.listing (
                                id bigint NOT NULL,
                                description character varying(255),
                                listing_type character varying(255),
                                market_type character varying(255),
                                minimum_quantity integer,
                                price numeric(38,2),
                                quantity_in_stock bigint,
                                status character varying(255),
                                title character varying(255),
                                version bigint,
                                category_id bigint,
                                platform_id bigint,
                                product_id bigint,
                                region_id bigint,
                                seller_id uuid,
                                CONSTRAINT listing_listing_type_check CHECK (((listing_type)::text = ANY ((ARRAY['INGAMEMANUALTRADE'::character varying, 'AUTODELIVERY'::character varying])::text[]))),
    CONSTRAINT listing_market_type_check CHECK (((market_type)::text = ANY ((ARRAY['INGAME'::character varying, 'DIGITAL'::character varying])::text[]))),
    CONSTRAINT listing_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'RESERVED'::character varying, 'SOLD'::character varying, 'PAUSED'::character varying, 'DELETED'::character varying])::text[])))
);


--
-- Name: listing_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.listing_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: order_item; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.order_item (
                                   id uuid NOT NULL,
                                   category_id bigint,
                                   category_name_snapshot character varying(255),
                                   line_total numeric(38,2),
                                   listing_id bigint,
                                   listing_title_snapshot character varying(255),
                                   platform_id bigint,
                                   platform_name_snapshot character varying(255),
                                   product_id bigint,
                                   product_name_snapshot character varying(255),
                                   quantity bigint,
                                   region_id bigint,
                                   region_name_snapshot character varying(255),
                                   seller_id uuid,
                                   seller_name_snapshot character varying(255),
                                   unit_price numeric(38,2),
                                   order_id uuid NOT NULL
);


--
-- Name: orders; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.orders (
                               id uuid NOT NULL,
                               buyer_id uuid,
                               completed_at timestamp(6) with time zone,
                               created_at timestamp(6) with time zone,
                               currency character varying(255) NOT NULL,
                               delivered_at timestamp(6) with time zone,
                               expires_at timestamp(6) with time zone,
                               fulfillment_status character varying(255),
                               order_status character varying(255),
                               paid_at timestamp(6) with time zone,
                               payment_status character varying(255),
                               platform_fee_amount numeric(38,2),
                               subtotal_amount numeric(38,2),
                               total_amount numeric(38,2),
                               version bigint,
                               CONSTRAINT orders_currency_check CHECK (((currency)::text = ANY ((ARRAY['EUR'::character varying, 'USD'::character varying, 'JPN'::character varying, 'RUB'::character varying])::text[]))),
    CONSTRAINT orders_fulfillment_status_check CHECK (((fulfillment_status)::text = ANY ((ARRAY['NOT_STARTED'::character varying, 'AWAITING_SELLER'::character varying, 'IN_PROGRESS'::character varying, 'READY_FOR_DELIVERY'::character varying, 'DELIVERED'::character varying, 'ACCEPTED'::character varying, 'FAILED'::character varying, 'CANCELLED'::character varying])::text[]))),
    CONSTRAINT orders_order_status_check CHECK (((order_status)::text = ANY ((ARRAY['PENDING_PAYMENT'::character varying, 'CONFIRMED'::character varying, 'IN_FULFILLMENT'::character varying, 'DELIVERED'::character varying, 'COMPLETED'::character varying, 'CANCELLED'::character varying, 'EXPIRED'::character varying, 'DISPUTED'::character varying])::text[]))),
    CONSTRAINT orders_payment_status_check CHECK (((payment_status)::text = ANY ((ARRAY['NOT_STARTED'::character varying, 'PROCESSING'::character varying, 'CAPTURED'::character varying, 'FAILED'::character varying, 'REFUNDED'::character varying, 'CHARGEBACK'::character varying])::text[])))
);


--
-- Name: outbox_message; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.outbox_message (
                                       id bigint NOT NULL,
                                       aggregate_id bigint,
                                       aggregate_type character varying(255),
                                       created_at timestamp(6) with time zone,
                                       error_message character varying(255),
                                       event_type character varying(255),
                                       payload text,
                                       processed_at timestamp(6) with time zone,
                                       retry_count integer NOT NULL
);


--
-- Name: outbox_message_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

ALTER TABLE public.outbox_message ALTER COLUMN id ADD GENERATED BY DEFAULT AS IDENTITY (
    SEQUENCE NAME public.outbox_message_id_seq
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1
);


--
-- Name: payments; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.payments (
                                 id uuid NOT NULL,
                                 amount numeric(38,2) NOT NULL,
                                 buyer_id uuid NOT NULL,
                                 checkout_url character varying(255),
                                 completed_at timestamp(6) with time zone,
                                 created_at timestamp(6) with time zone,
                                 currency character varying(255) NOT NULL,
                                 idempotency_key uuid NOT NULL,
                                 order_id uuid NOT NULL,
                                 provider character varying(255) NOT NULL,
                                 provider_payment_id character varying(255),
                                 status character varying(255) NOT NULL,
                                 version bigint,
                                 CONSTRAINT payments_currency_check CHECK (((currency)::text = ANY ((ARRAY['EUR'::character varying, 'USD'::character varying, 'JPN'::character varying, 'RUB'::character varying])::text[]))),
    CONSTRAINT payments_status_check CHECK (((status)::text = ANY ((ARRAY['NOT_STARTED'::character varying, 'PROCESSING'::character varying, 'CAPTURED'::character varying, 'FAILED'::character varying, 'REFUNDED'::character varying, 'CHARGEBACK'::character varying])::text[])))
);


--
-- Name: platform; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.platform (
                                 id bigint NOT NULL,
                                 name character varying(255),
                                 product_id bigint
);


--
-- Name: platform_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.platform_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: product; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.product (
                                id bigint NOT NULL,
                                keywords jsonb,
                                market_type character varying(255),
                                name character varying(255),
                                CONSTRAINT product_market_type_check CHECK (((market_type)::text = ANY ((ARRAY['INGAME'::character varying, 'DIGITAL'::character varying])::text[])))
);


--
-- Name: product_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.product_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: region; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.region (
                               id bigint NOT NULL,
                               name character varying(255),
                               product_id bigint
);


--
-- Name: region_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.region_seq
    START WITH 1
    INCREMENT BY 50
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: search_listing; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.search_listing (
                                       id bigint NOT NULL,
                                       category_id bigint,
                                       category_name character varying(255),
                                       category_type character varying(255),
                                       description text,
                                       listing_type character varying(255),
                                       market_type character varying(255),
                                       platform_id bigint,
                                       platform_name character varying(255),
                                       price numeric(38,2),
                                       product_id bigint,
                                       product_name character varying(255),
                                       quantity_in_stock integer NOT NULL,
                                       region_id bigint,
                                       region_name character varying(255),
                                       seller_id uuid,
                                       seller_name character varying(255),
                                       status character varying(255),
                                       title character varying(255),
                                       CONSTRAINT search_listing_category_type_check CHECK (((category_type)::text = ANY ((ARRAY['CURRENCY'::character varying, 'ACCOUNT'::character varying, 'ITEMS'::character varying, 'SERVICE'::character varying, 'TOPUPS'::character varying, 'GAMES'::character varying, 'SOFTWARE'::character varying, 'GIFTCARDS'::character varying, 'COURSES'::character varying, 'SUBSCRIPTIONS'::character varying])::text[]))),
    CONSTRAINT search_listing_listing_type_check CHECK (((listing_type)::text = ANY ((ARRAY['INGAMEMANUALTRADE'::character varying, 'AUTODELIVERY'::character varying])::text[]))),
    CONSTRAINT search_listing_market_type_check CHECK (((market_type)::text = ANY ((ARRAY['INGAME'::character varying, 'DIGITAL'::character varying])::text[]))),
    CONSTRAINT search_listing_status_check CHECK (((status)::text = ANY ((ARRAY['ACTIVE'::character varying, 'RESERVED'::character varying, 'SOLD'::character varying, 'PAUSED'::character varying, 'DELETED'::character varying])::text[])))
);


--
-- Name: search_platform; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.search_platform (
                                        id bigint NOT NULL,
                                        name character varying(255),
                                        product_id bigint,
                                        product_name character varying(255)
);


--
-- Name: search_product; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.search_product (
                                       id bigint NOT NULL,
                                       categories jsonb,
                                       keywords jsonb,
                                       market_type character varying(255),
                                       name character varying(255),
                                       CONSTRAINT search_product_market_type_check CHECK (((market_type)::text = ANY ((ARRAY['INGAME'::character varying, 'DIGITAL'::character varying])::text[])))
);


--
-- Name: search_region; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.search_region (
                                      id bigint NOT NULL,
                                      name character varying(255),
                                      product_id bigint,
                                      product_name character varying(255)
);


--
-- Name: users; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.users (
                              id uuid NOT NULL,
                              created_at timestamp(6) with time zone,
                              email character varying(255) NOT NULL,
                              password_hash character varying(255) NOT NULL,
                              role character varying(255),
                              username character varying(255) NOT NULL,
                              CONSTRAINT users_role_check CHECK (((role)::text = ANY ((ARRAY['CUSTOMER'::character varying, 'SELLER'::character varying, 'ADMIN'::character varying])::text[])))
);


--
-- Name: category category_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.category
    ADD CONSTRAINT category_pkey PRIMARY KEY (id);

--
-- Name: listing listing_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT listing_pkey PRIMARY KEY (id);


--
-- Name: order_item order_item_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_item
    ADD CONSTRAINT order_item_pkey PRIMARY KEY (id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: outbox_message outbox_message_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.outbox_message
    ADD CONSTRAINT outbox_message_pkey PRIMARY KEY (id);


--
-- Name: payments payments_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT payments_pkey PRIMARY KEY (id);


--
-- Name: platform platform_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.platform
    ADD CONSTRAINT platform_pkey PRIMARY KEY (id);


--
-- Name: product product_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.product
    ADD CONSTRAINT product_pkey PRIMARY KEY (id);


--
-- Name: region region_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region
    ADD CONSTRAINT region_pkey PRIMARY KEY (id);


--
-- Name: search_listing search_listing_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.search_listing
    ADD CONSTRAINT search_listing_pkey PRIMARY KEY (id);


--
-- Name: search_platform search_platform_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.search_platform
    ADD CONSTRAINT search_platform_pkey PRIMARY KEY (id);


--
-- Name: search_product search_product_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.search_product
    ADD CONSTRAINT search_product_pkey PRIMARY KEY (id);


--
-- Name: search_region search_region_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.search_region
    ADD CONSTRAINT search_region_pkey PRIMARY KEY (id);


--
-- Name: order_item uk5gjhq2fmknk50h8859nf0bcmx; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_item
    ADD CONSTRAINT uk5gjhq2fmknk50h8859nf0bcmx UNIQUE (order_id);


--
-- Name: users uk6dotkott2kjsp8vw4d0m25fb7; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT uk6dotkott2kjsp8vw4d0m25fb7 UNIQUE (email);


--
-- Name: payments uk_payment_idempotency_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT uk_payment_idempotency_key UNIQUE (idempotency_key);


--
-- Name: payments uk_payment_provider_reference; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.payments
    ADD CONSTRAINT uk_payment_provider_reference UNIQUE (provider, provider_payment_id);


--
-- Name: users ukr43af9ap4edm43mmtq01oddj6; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT ukr43af9ap4edm43mmtq01oddj6 UNIQUE (username);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);

--
-- Name: listing fkay6b482uqj64icabim1h24vc1; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT fkay6b482uqj64icabim1h24vc1 FOREIGN KEY (seller_id) REFERENCES public.users(id);


--
-- Name: region fkclwynqw6fmescx1qmrs4dkgus; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region
    ADD CONSTRAINT fkclwynqw6fmescx1qmrs4dkgus FOREIGN KEY (product_id) REFERENCES public.product(id);


--
-- Name: listing fkihh4sybr84ylwhn05uol8o8dh; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT fkihh4sybr84ylwhn05uol8o8dh FOREIGN KEY (category_id) REFERENCES public.category(id);


--
-- Name: listing fkjgkxg4cyd9dx17qgp6imjwu1n; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT fkjgkxg4cyd9dx17qgp6imjwu1n FOREIGN KEY (platform_id) REFERENCES public.platform(id);


--
-- Name: listing fkm16knef6gil9b059ivoe5wt5; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT fkm16knef6gil9b059ivoe5wt5 FOREIGN KEY (product_id) REFERENCES public.product(id);


--
-- Name: listing fknmdyal7nuv4avcov2se1lsfxi; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.listing
    ADD CONSTRAINT fknmdyal7nuv4avcov2se1lsfxi FOREIGN KEY (region_id) REFERENCES public.region(id);


--
-- Name: platform fknx2ssbvmnneureht6ge1txav; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.platform
    ADD CONSTRAINT fknx2ssbvmnneureht6ge1txav FOREIGN KEY (product_id) REFERENCES public.product(id);


--
-- Name: category fkqqm689b1x9dotoq6okskaxnx4; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.category
    ADD CONSTRAINT fkqqm689b1x9dotoq6okskaxnx4 FOREIGN KEY (product_id) REFERENCES public.product(id);


--
-- Name: order_item fkt4dc2r9nbvbujrljv3e23iibt; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.order_item
    ADD CONSTRAINT fkt4dc2r9nbvbujrljv3e23iibt FOREIGN KEY (order_id) REFERENCES public.orders(id);


--
-- PostgreSQL database dump complete
--

