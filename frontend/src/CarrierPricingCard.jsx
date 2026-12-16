import "./Styles.css";

const carrierPricing = {
  FastShip: {
    description:
      "Flexible pricing with competitive base rates and fragile handling fees.",
    basePrices: [
      ["Small", "Up to 10,000 cm³", "EGP 70", "EGP 90"],
      ["Medium", "10,001–30,000 cm³", "EGP 95", "EGP 115"],
      ["Large", "Above 30,000 cm³", "EGP 120", "EGP 200"],
    ],
    insurance: {
      rate: "5% of item value",
      fees: [5, 10, 15],
    },
    cod: "EGP 50 per shipment",
    fragile: [
      ["Small", "5% of item value"],
      ["Medium", "15% of item value"],
      ["Large", "35% of item value"],
    ],
    deliveryOptions: [
      ["STANDARD", "EGP 0", "No additional charge"],
      ["EXPRESS", "EGP 60", "Additional charge"],
      ["OVERNIGHT", "EGP 100", "Additional charge"],
    ],
    advantages: [
      "Lower base rates for small and medium packages",
      "Lower fragile handling rates for small and medium packages",
      "Lower fixed insurance fees",
    ],
  },

  NileExpress: {
    description:
      "Competitive optional service fees and express delivery pricing.",
    basePrices: [
      ["Small", "Up to 10,000 cm³", "EGP 90", "EGP 110"],
      ["Medium", "10,001–30,000 cm³", "EGP 110", "EGP 135"],
      ["Large", "Above 30,000 cm³", "EGP 170", "EGP 200"],
    ],
    insurance: {
      rate: "2% of item value",
      fees: [15, 20, 25],
    },
    cod: "EGP 45 per shipment",
    fragile: [
      ["Small", "10% of item value"],
      ["Medium", "20% of item value"],
      ["Large", "30% of item value"],
    ],
    deliveryOptions: [
      ["STANDARD", "EGP 0", "No additional charge"],
      ["EXPRESS", "EGP 50", "Additional charge"],
      ["OVERNIGHT", "EGP 90", "Additional charge"],
    ],
    advantages: [
      "Lower insurance percentage rate",
      "Lower cash on delivery fee",
      "Lower express and overnight delivery surcharges",
      "Lower fragile handling rate for large packages",
    ],
  },
};

export default function CarrierPricingCard({ carrier }) {
  const pricing = carrierPricing[carrier];

  if (!pricing) return null;

  return (
    <div className="carrier-pricing-card">
      <div className="carrier-card-heading">
        <h2>{carrier}</h2>
        <p>{pricing.description}</p>
      </div>

      <section className="pricing-section">
        <h3>1. Base Shipping Rates</h3>
        <p>The base charge depends on parcel volume and destination city.</p>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Package</th>
                <th>Volume</th>
                <th>Cairo</th>
                <th>Other Cities</th>
              </tr>
            </thead>
            <tbody>
              {pricing.basePrices.map((row) => (
                <tr key={row[0]}>
                  {row.map((value, index) => (
                    <td key={index}>{value}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="pricing-section">
        <h3>2. Insurance</h3>
        <p>
          Insurance is calculated as a percentage of the declared item value,
          plus a package-size fee.
        </p>
        <p>
          <strong>Rate:</strong> {pricing.insurance.rate}
        </p>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Package Size</th>
                <th>Additional Fee</th>
              </tr>
            </thead>
            <tbody>
              {pricing.insurance.fees.map((fee, index) => (
                <tr key={index}>
                  <td>{["Small", "Medium", "Large"][index]}</td>
                  <td>EGP {fee}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="pricing-section">
        <h3>3. Cash on Delivery (COD)</h3>
        <p>
          A fixed fee is charged when the carrier collects payment from the
          recipient.
        </p>
        <strong>{pricing.cod}</strong>
      </section>

      <section className="pricing-section">
        <h3>4. Fragile Handling</h3>
        <p>
          An additional percentage of the declared item value is charged based
          on package size.
        </p>

        <table>
          <thead>
            <tr>
              <th>Package Size</th>
              <th>Handling Rate</th>
            </tr>
          </thead>
          <tbody>
            {pricing.fragile.map(([size, rate]) => (
              <tr key={size}>
                <td>{size}</td>
                <td>{rate}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className="pricing-section">
        <h3>5. Delivery Options</h3>

        <p>
          Choose the delivery speed that suits your shipment. Each option has a
          different additional fee.
        </p>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Service</th>
                <th>Additional Fee</th>
                <th>Pricing</th>
              </tr>
            </thead>

            <tbody>
              {pricing.deliveryOptions.map(([service, fee, description]) => (
                <tr key={service}>
                  <td>
                    <strong>{service}</strong>
                  </td>
                  <td>{fee}</td>
                  <td>{description}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="pricing-section">
        <h3>Carrier Advantages</h3>
        <ul>
          {pricing.advantages.map((advantage) => (
            <li key={advantage}>{advantage}</li>
          ))}
        </ul>
      </section>
    </div>
  );
}
