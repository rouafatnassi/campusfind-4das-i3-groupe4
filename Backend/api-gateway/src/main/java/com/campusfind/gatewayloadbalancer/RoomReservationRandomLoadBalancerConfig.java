package com.campusfind.gatewayloadbalancer;

import java.util.Objects;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.loadbalancer.core.RandomLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ReactorLoadBalancer;
import org.springframework.cloud.loadbalancer.core.ServiceInstanceListSupplier;
import org.springframework.cloud.loadbalancer.support.LoadBalancerClientFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
public class RoomReservationRandomLoadBalancerConfig {

	@Bean
	ReactorLoadBalancer<ServiceInstance> randomLoadBalancer(
			Environment environment,
			LoadBalancerClientFactory factory) {
		String serviceId = Objects.requireNonNull(
				environment.getProperty(LoadBalancerClientFactory.PROPERTY_NAME),
				"Room Reservation LoadBalancer service id is required");
		ObjectProvider<ServiceInstanceListSupplier> supplier =
				factory.getLazyProvider(serviceId, ServiceInstanceListSupplier.class);
		return new RandomLoadBalancer(supplier, serviceId);
	}
}
