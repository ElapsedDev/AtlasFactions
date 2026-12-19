# Faction payout contact

A faction may store a payout contact for staff. The commands record and display that contact. They do not send a payment.

| Command | What it does |
| --- | --- |
| `/f setpaypal <email>` | Set the faction's contact using the `PAYPAL_SET` faction action. |
| `/f seepaypal [faction]` | Read a stored contact with administrator bypass permission. |

![Chat confirms the sample contact ember@example.org and displays it in a staff lookup.](../assets/gameplay/faction-payout-contact.png)

Enable or disable the command pair with `commands.paypal` in `factions.yml`. Live faction data may contain contacts entered by players. Use fresh data for a public demo.
