FROM nginx:1.27-alpine

# SPA static files
COPY static/ /usr/share/nginx/html/

# Reverse-proxy config for /api and /actuator
COPY web/nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

HEALTHCHECK --interval=10s --timeout=3s --retries=5 \
    CMD wget --quiet --tries=1 --spider http://localhost/ || exit 1
