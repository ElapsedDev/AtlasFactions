# Faction payout contact

A faction may store a payout contact for staff. The commands record and display that contact. They do not send a payment.

| Command | What it does |
| --- | --- |
| `/f setpaypal <email>` | Set the faction's contact with the required faction action and permission. |
| `/f seepaypal [faction]` | Read a stored contact with administrator bypass permission. |

Enable or disable the command pair with `commands.paypal` in `factions.yml`. Live faction data may contain contacts entered by players. Use fresh data for a public demo.
