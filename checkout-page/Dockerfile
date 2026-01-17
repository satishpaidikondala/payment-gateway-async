FROM node:18-alpine AS build
WORKDIR /app

# Install dependencies for Main App
COPY package*.json ./
RUN npm install

# Copy all source (including checkout-widget folder)
COPY . .

# Build Main App (Vite)
RUN npm run build

# Build Widget
WORKDIR /app/checkout-widget
RUN npm install
RUN npm run build

FROM nginx:alpine
# Copy Main App
COPY --from=build /app/dist /usr/share/nginx/html

# Copy Widget Output
COPY --from=build /app/checkout-widget/dist/checkout.js /usr/share/nginx/html/checkout.js

COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
