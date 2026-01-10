#!/bin/bash

# ===========================================
# Deployment Script for Solana MCP Server
# ===========================================

set -e

echo "🚀 Solana MCP Server Deployment Options"
echo "========================================"
echo ""

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

print_option() {
    echo -e "${BLUE}$1${NC}"
}

print_command() {
    echo -e "${GREEN}   $1${NC}"
}

print_note() {
    echo -e "${YELLOW}   Note: $1${NC}"
}

echo "Choose your deployment platform:"
echo ""

# Option 1: Railway
print_option "1️⃣  Railway (Easiest - Free tier available)"
echo "   - Go to https://railway.app"
echo "   - Connect your GitHub repo"
echo "   - Railway auto-detects Dockerfile"
print_command "Or use CLI: npm install -g @railway/cli && railway login && railway up"
echo ""

# Option 2: Render
print_option "2️⃣  Render (Great free tier)"
echo "   - Go to https://render.com"
echo "   - New > Web Service > Connect repo"
echo "   - Select 'Docker' as environment"
print_note "render.yaml in repo will auto-configure"
echo ""

# Option 3: Fly.io
print_option "3️⃣  Fly.io (Best performance)"
echo "   - Install: brew install flyctl (macOS)"
print_command "flyctl auth signup"
print_command "flyctl launch"
print_command "flyctl deploy"
print_note "Generous free tier with global edge deployment"
echo ""

# Option 4: DigitalOcean
print_option "4️⃣  DigitalOcean App Platform"
echo "   - Go to https://cloud.digitalocean.com/apps"
echo "   - Create App > Connect GitHub"
echo "   - Auto-detects Dockerfile"
print_note "Starting at \$5/month"
echo ""

# Option 5: Google Cloud Run
print_option "5️⃣  Google Cloud Run (Serverless)"
print_command "gcloud auth login"
print_command "gcloud run deploy solana-mcp --source . --region us-central1 --allow-unauthenticated"
print_note "Pay per request, great for variable traffic"
echo ""

# Option 6: Local Docker
print_option "6️⃣  Local Docker Testing"
print_command "docker build -t solana-mcp ."
print_command "docker run -p 8090:8090 solana-mcp"
echo "   Or with docker-compose:"
print_command "docker-compose up --build"
echo ""

echo "========================================"
echo "After deployment, your MCP server will be available at:"
echo "  - SSE Endpoint: https://your-app-url/mcp/messages"
echo "  - Health Check: https://your-app-url/actuator/health"
echo ""
