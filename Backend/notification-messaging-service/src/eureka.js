const { Eureka } = require('eureka-js-client');
const { PORT, EUREKA_HOST, EUREKA_PORT, INSTANCE_HOST, INSTANCE_IP } = require('./config');

/**
 * Enregistrement dans Eureka (meme methode que le service Node du projet de classe).
 * vipAddress = nom utilise par la Gateway : lb://notification-service
 */
function creerClientEureka() {
  return new Eureka({
    instance: {
      app: 'NOTIFICATION-SERVICE',
      instanceId: `${INSTANCE_HOST}:notification-service:${PORT}`,
      hostName: INSTANCE_HOST,
      ipAddr: INSTANCE_IP,
      homePageUrl: `http://${INSTANCE_HOST}:${PORT}/`,
      statusPageUrl: `http://${INSTANCE_HOST}:${PORT}/actuator/info`,
      healthCheckUrl: `http://${INSTANCE_HOST}:${PORT}/actuator/health`,
      port: { $: PORT, '@enabled': 'true' },
      vipAddress: 'notification-service',
      dataCenterInfo: {
        '@class': 'com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo',
        name: 'MyOwn'
      }
    },
    eureka: {
      host: EUREKA_HOST,
      port: EUREKA_PORT,
      servicePath: '/eureka/apps/',
      registerWithEureka: true,
      fetchRegistry: false,
      maxRetries: 10,
      requestRetryDelay: 3000
    },
    logger: { debug() {}, info() {}, warn: console.warn, error: console.error }
  });
}

module.exports = { creerClientEureka };
