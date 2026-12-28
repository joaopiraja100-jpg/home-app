# The API's rules stay apart from the database and HTTP

The rules of the API do not know PostgreSQL, HTTP or the contract with the phones. They say what they need through interfaces of our own, and adapters implement them. We may change the database, the login provider or the contract, and none of that should mean writing the rules again. It costs a translation at each edge, and CI refuses a rule that imports a tool.
