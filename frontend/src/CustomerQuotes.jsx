import "./Styles.css";
import CarrierPricingCard from "./CarrierPricingCard";

export default function CustomerQuotes() {
  return (
    <div className="comparison-page">
      <div className="comparison-header">
        <span className="comparison-label">CARRIER CATALOGUE</span>

        <h1>Explore Available Carriers</h1>

        <p>
          Discover available courier services, compare their pricing structures,
          and find the carrier that best suits your business. Actual shipping
          prices depend on your shipment details.
        </p>
      </div>

      <div className="carrier-pricing-grid">
        <CarrierPricingCard carrier="FastShip" />
        <CarrierPricingCard carrier="NileExpress" />
      </div>

      <div className="pricing-note">
        <h3>How is the final shipping price calculated?</h3>

        <p>
          The final shipping price is calculated by adding the base shipping
          cost, any selected optional services, and the delivery surcharge.
        </p>

        <div className="pricing-formula">
          <span>Base Shipping Price</span>
          <strong>+</strong>
          <span>Optional Services</span>
          <strong>+</strong>
          <span>Delivery Fee</span>
          <strong>=</strong>
          <span className="formula-total">Total Shipping Cost</span>
        </div>

        <p className="pricing-hint">
          Optional services include insurance, fragile handling, and cash on
          delivery. Only selected services are included in the final price.
        </p>

        <a href="#/new-shipment" className="btn btn-primary">
          Create a shipment
        </a>
      </div>
    </div>
  );
}
