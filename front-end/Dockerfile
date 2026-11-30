# Le front est compile sur la machine (npm run build), l'image ne fait que le servir avec nginx.
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/ecom-front/browser /usr/share/nginx/html
