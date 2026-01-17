import './styles.css';

class PaymentGateway {
  constructor(options) {
    this.options = options || {};
    this.key = this.options.key;
    this.orderId = this.options.orderId;
    this.onSuccess = this.options.onSuccess;
    this.onFailure = this.options.onFailure;
    this.onClose = this.options.onClose;
    
    this.handleMessage = this.handleMessage.bind(this);
    this.close = this.close.bind(this);
  }

  open() {
    if (document.getElementById('payment-gateway-modal')) return;

    const modal = document.createElement('div');
    modal.id = 'payment-gateway-modal';
    modal.dataset.testId = 'payment-modal';
    modal.innerHTML = `
      <div class="modal-overlay">
        <div class="modal-content">
          <button data-test-id="close-modal-button" class="close-button">×</button>
          <iframe 
            data-test-id="payment-iframe"
            src="${this.getCheckoutUrl()}"
            allow="payment"
          ></iframe>
        </div>
      </div>
    `;

    document.body.appendChild(modal);

    const closeBtn = modal.querySelector('.close-button');
    if (closeBtn) {
        closeBtn.addEventListener('click', this.close);
    }

    window.addEventListener('message', this.handleMessage);
  }

  getCheckoutUrl() {
    const baseUrl = 'http://localhost:3001'; 
    return `${baseUrl}/checkout?order_id=${this.orderId}&key=${this.key}&embedded=true`;
  }

  close() {
    const modal = document.getElementById('payment-gateway-modal');
    if (modal) {
      modal.remove();
    }
    window.removeEventListener('message', this.handleMessage);
    if (this.onClose) this.onClose();
  }

  handleMessage(event) {
    if (event.data.type === 'payment_success') {
      if (this.onSuccess) this.onSuccess(event.data.data);
      this.close();
    } else if (event.data.type === 'payment_failed') {
      if (this.onFailure) this.onFailure(event.data.data);
    } else if (event.data.type === 'close_modal') {
      this.close();
    }
  }
}

if (typeof window !== 'undefined') {
    window.PaymentGateway = PaymentGateway;
}

export default PaymentGateway;
