import {networkInterfaces} from 'node:os';
const lanHosts=Object.values(networkInterfaces()).flatMap(items=>(items||[]).filter(item=>!item.internal&&item.family==='IPv4').map(item=>item.address));
/** @type {import('next').NextConfig} */
const config = {
  allowedDevOrigins: ['127.0.0.1', ...lanHosts],
  serverExternalPackages: ['@neondatabase/serverless'],
  poweredByHeader: false,
  distDir: process.env.NODE_ENV === 'development' ? '.next-dev' : '.next',
};
export default config;
