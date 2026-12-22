package tn.campusfind.campusissues.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
		boolean demoMode,
		List<Long> demoAdminIds
) {
	public SecurityProperties {
		demoAdminIds = demoAdminIds == null ? List.of() : List.copyOf(demoAdminIds);
	}
}
