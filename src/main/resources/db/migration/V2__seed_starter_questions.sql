-- =====================================================================
-- Starter content: 10 topics, 15 questions, 3 hints each.
-- All questions use the food_delivery sandbox dataset.
-- Every solution here was run and checked against that dataset,
-- together with a second, different correct solution.
-- =====================================================================

INSERT INTO topics (slug, name) VALUES
 ('where',            'WHERE'),
 ('order-by',         'ORDER BY'),
 ('like',             'LIKE'),
 ('group-by',         'GROUP BY'),
 ('having',           'HAVING'),
 ('inner-join',       'INNER JOIN'),
 ('left-join',        'LEFT JOIN'),
 ('self-join',        'Self join'),
 ('subquery',         'Subquery'),
 ('window-functions', 'Window functions');

-- ---------------------------------------------------------------------
-- BEGINNER
-- ---------------------------------------------------------------------
INSERT INTO questions (slug, title, level, dataset_schema, requester, story, solution_sql, ordered_result, status, explanation, sort_order) VALUES
('customers-from-mumbai', 'Customers from Mumbai', 'BEGINNER', 'food_delivery',
 'Neha, city launch manager',
 $$We're running a weekend offer only in Mumbai. Send me the names of all customers who live in Mumbai, sorted A to Z.$$,
 $$SELECT name
FROM customers
WHERE city = 'Mumbai'
ORDER BY name;$$,
 TRUE, 'PUBLISHED',
 $$WHERE keeps only the rows where city is Mumbai, and ORDER BY name sorts them alphabetically. Text values go in single quotes. Because the question says "sorted A to Z", the order of rows is checked too.$$, 1),

('top-rated-restaurants', 'Top-rated restaurants', 'BEGINNER', 'food_delivery',
 'Karan, partnerships team',
 $$We want to feature our best restaurants on the home screen. List the name and rating of every restaurant rated 4.5 or higher.$$,
 $$SELECT name, rating
FROM restaurants
WHERE rating >= 4.5;$$,
 FALSE, 'PUBLISHED',
 $$>= means "greater than or equal to", so a rating of exactly 4.5 is included. Using > 4.5 would miss Punjab Da Dhaba.$$, 2),

('five-biggest-orders', 'Five biggest orders', 'BEGINNER', 'food_delivery',
 'Neha, city launch manager',
 $$Which were our 5 biggest orders by amount? Show the order id and amount, largest first. Include cancelled orders too.$$,
 $$SELECT id, amount
FROM orders
ORDER BY amount DESC
LIMIT 5;$$,
 TRUE, 'PUBLISHED',
 $$ORDER BY amount DESC sorts from largest to smallest, and LIMIT 5 keeps only the first five rows. Without DESC you would get the five smallest orders.$$, 3),

('names-starting-with-a', 'Names starting with A', 'BEGINNER', 'food_delivery',
 'Pooja, marketing',
 $$For a fun campaign, I need the names of all customers whose name starts with the letter A.$$,
 $$SELECT name
FROM customers
WHERE name LIKE 'A%';$$,
 FALSE, 'PUBLISHED',
 $$LIKE matches text patterns. % means "any number of any characters", so 'A%' matches every name that begins with a capital A. In PostgreSQL, LIKE is case-sensitive; ILIKE ignores case.$$, 4);

-- ---------------------------------------------------------------------
-- EASY
-- ---------------------------------------------------------------------
INSERT INTO questions (slug, title, level, dataset_schema, requester, story, solution_sql, ordered_result, status, explanation, sort_order) VALUES
('orders-by-status', 'Orders by status', 'EASY', 'food_delivery',
 'Karan, finance',
 $$How many orders were delivered and how many were cancelled? Show each status with its count.$$,
 $$SELECT status, COUNT(*) AS order_count
FROM orders
GROUP BY status;$$,
 FALSE, 'PUBLISHED',
 $$GROUP BY status puts all rows with the same status into one group, and COUNT(*) counts the rows in each group. Every column in the SELECT must either be in GROUP BY or inside an aggregate like COUNT.$$, 1),

('revenue-per-restaurant', 'Revenue per restaurant', 'EASY', 'food_delivery',
 'Karan, finance',
 $$We pay restaurants only for delivered orders. For each restaurant_id, what is the total amount of its delivered orders?$$,
 $$SELECT restaurant_id, SUM(amount) AS revenue
FROM orders
WHERE status = 'DELIVERED'
GROUP BY restaurant_id;$$,
 FALSE, 'PUBLISHED',
 $$WHERE runs before GROUP BY, so cancelled orders are removed first and never reach the SUM. Filtering on status is the step most people forget here.$$, 2),

('popular-cuisines', 'Popular cuisines', 'EASY', 'food_delivery',
 'Karan, partnerships team',
 $$Which cuisines are offered by 2 or more restaurants? Show the cuisine and how many restaurants offer it.$$,
 $$SELECT cuisine, COUNT(*) AS restaurant_count
FROM restaurants
GROUP BY cuisine
HAVING COUNT(*) >= 2;$$,
 FALSE, 'PUBLISHED',
 $$WHERE filters rows before grouping; HAVING filters groups after grouping. Since "2 or more restaurants" is a condition on the group's count, it must go in HAVING.$$, 3);

-- ---------------------------------------------------------------------
-- MEDIUM
-- ---------------------------------------------------------------------
INSERT INTO questions (slug, title, level, dataset_schema, requester, story, solution_sql, ordered_result, status, explanation, sort_order) VALUES
('customers-who-never-ordered', 'Customers who never ordered', 'MEDIUM', 'food_delivery',
 'Pooja, marketing',
 $$I want to send a welcome coupon to customers who signed up but never placed a single order. Give me their names.$$,
 $$SELECT c.name
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.id
WHERE o.id IS NULL;$$,
 FALSE, 'PUBLISHED',
 $$A LEFT JOIN keeps every customer, even those with no matching order. For those customers the order columns come back as NULL, so WHERE o.id IS NULL keeps exactly them. NOT EXISTS is another correct way to write this.$$, 1),

('cancelled-order-details', 'Cancelled order details', 'MEDIUM', 'food_delivery',
 'Ravi, customer support',
 $$For every cancelled order, show the order id, the customer's name and the restaurant's name.$$,
 $$SELECT o.id, c.name AS customer_name, r.name AS restaurant_name
FROM orders o
JOIN customers c   ON c.id = o.customer_id
JOIN restaurants r ON r.id = o.restaurant_id
WHERE o.status = 'CANCELLED';$$,
 FALSE, 'PUBLISHED',
 $$Each JOIN connects one more table using its id. Table aliases (o, c, r) keep the query short and make it clear which table each column comes from, which matters here because both customers and restaurants have a column called name.$$, 2),

('above-average-orders', 'Orders above average', 'MEDIUM', 'food_delivery',
 'Karan, finance',
 $$Which orders had an amount higher than the average amount of all orders? Show the order id and amount.$$,
 $$SELECT id, amount
FROM orders
WHERE amount > (SELECT AVG(amount) FROM orders);$$,
 FALSE, 'PUBLISHED',
 $$You can't write WHERE amount > AVG(amount), because aggregates are not allowed in WHERE. The subquery calculates the average once, and the outer query compares every order against it.$$, 3);

-- ---------------------------------------------------------------------
-- HARD
-- ---------------------------------------------------------------------
INSERT INTO questions (slug, title, level, dataset_schema, requester, story, solution_sql, ordered_result, status, explanation, sort_order) VALUES
('top-restaurant-per-city', 'Top restaurant in each city', 'HARD', 'food_delivery',
 'Neha, city launch manager',
 $$For each city, which restaurant earned the most from delivered orders? Show the city, the restaurant name and its delivered revenue. Ignore restaurants with no delivered orders.$$,
 $$WITH revenue AS (
    SELECT r.city, r.name, SUM(o.amount) AS revenue,
           RANK() OVER (PARTITION BY r.city ORDER BY SUM(o.amount) DESC) AS rnk
    FROM restaurants r
    JOIN orders o ON o.restaurant_id = r.id
    WHERE o.status = 'DELIVERED'
    GROUP BY r.city, r.name
)
SELECT city, name, revenue
FROM revenue
WHERE rnk = 1;$$,
 FALSE, 'PUBLISHED',
 $$This is the "top N per group" pattern. First calculate revenue per restaurant, then RANK() OVER (PARTITION BY city ...) numbers restaurants within each city by revenue. Keeping rnk = 1 gives the top restaurant per city. A window function can't be used directly in WHERE, which is why it goes inside a CTE first.$$, 1),

('running-daily-revenue', 'Running total of daily revenue', 'HARD', 'food_delivery',
 'Karan, finance',
 $$For each day, show the date, that day's delivered revenue, and the running total of delivered revenue up to and including that day. Sort by date.$$,
 $$SELECT order_date,
       SUM(amount) AS daily_revenue,
       SUM(SUM(amount)) OVER (ORDER BY order_date) AS running_total
FROM orders
WHERE status = 'DELIVERED'
GROUP BY order_date
ORDER BY order_date;$$,
 TRUE, 'PUBLISHED',
 $$SUM(amount) with GROUP BY gives each day's revenue. Wrapping it in SUM(...) OVER (ORDER BY order_date) adds up those daily totals from the first day to the current one. Doing the daily sums in a CTE first and then the running total is an equally correct, easier-to-read version.$$, 2);

-- ---------------------------------------------------------------------
-- INTERVIEW
-- ---------------------------------------------------------------------
INSERT INTO questions (slug, title, level, track, dataset_schema, requester, story, solution_sql, ordered_result, status, interview_pattern, explanation, sort_order) VALUES
('second-highest-salary', 'Second highest salary', 'INTERVIEW', 'DEVELOPER', 'food_delivery',
 'Interviewer',
 $$Using the staff table, return the second highest salary. Be careful: more than one person can share the same salary.$$,
 $$SELECT MAX(salary) AS second_highest
FROM staff
WHERE salary < (SELECT MAX(salary) FROM staff);$$,
 FALSE, 'PUBLISHED', 'Nth highest value with ties',
 $$Two people share the top salary of 250000, so ORDER BY salary DESC LIMIT 1 OFFSET 1 would wrongly return 250000 again. Removing the highest salary first and taking the MAX of what is left gives 195000. DENSE_RANK() = 2 is another correct approach that also extends to "Nth highest".$$, 1),

('earns-more-than-manager', 'Earns more than their manager', 'INTERVIEW', 'DEVELOPER', 'food_delivery',
 'Interviewer',
 $$Using the staff table, find the names of staff members who earn more than their own manager.$$,
 $$SELECT e.name
FROM staff e
JOIN staff m ON m.id = e.manager_id
WHERE e.salary > m.salary;$$,
 FALSE, 'PUBLISHED', 'Self join',
 $$A self join uses the same table twice with different aliases: e for the employee and m for their manager. The join condition m.id = e.manager_id lines up each person with their manager, and then the salaries can be compared on the same row.$$, 2),

('second-order-per-customer', 'Each customer''s second order', 'INTERVIEW', 'DATA', 'food_delivery',
 'Interviewer',
 $$For every customer who has placed at least two orders, return their customer_id, the id of their second order and its order_date. "Second" means second by order_date.$$,
 $$SELECT customer_id, id AS order_id, order_date
FROM (
    SELECT customer_id, id, order_date,
           ROW_NUMBER() OVER (PARTITION BY customer_id ORDER BY order_date) AS rn
    FROM orders
) numbered
WHERE rn = 2;$$,
 FALSE, 'PUBLISHED', 'Nth event per user',
 $$ROW_NUMBER() OVER (PARTITION BY customer_id ORDER BY order_date) numbers each customer's orders 1, 2, 3 in date order. Keeping rn = 2 gives the second order. Customers with only one order never get a row number 2, so they drop out automatically.$$, 3);

-- ---------------------------------------------------------------------
-- Topics for each question
-- ---------------------------------------------------------------------
INSERT INTO question_topics (question_id, topic_id)
SELECT q.id, t.id
FROM (VALUES
  ('customers-from-mumbai', 'where'), ('customers-from-mumbai', 'order-by'),
  ('top-rated-restaurants', 'where'),
  ('five-biggest-orders', 'order-by'),
  ('names-starting-with-a', 'like'),
  ('orders-by-status', 'group-by'),
  ('revenue-per-restaurant', 'group-by'), ('revenue-per-restaurant', 'where'),
  ('popular-cuisines', 'having'), ('popular-cuisines', 'group-by'),
  ('customers-who-never-ordered', 'left-join'),
  ('cancelled-order-details', 'inner-join'),
  ('above-average-orders', 'subquery'),
  ('top-restaurant-per-city', 'window-functions'), ('top-restaurant-per-city', 'inner-join'),
  ('running-daily-revenue', 'window-functions'),
  ('second-highest-salary', 'subquery'),
  ('earns-more-than-manager', 'self-join'),
  ('second-order-per-customer', 'window-functions')
) AS m(question_slug, topic_slug)
JOIN questions q ON q.slug = m.question_slug
JOIN topics t    ON t.slug = m.topic_slug;

-- ---------------------------------------------------------------------
-- Hints (layer 1 = nudge, layer 2 = concept, layer 3 = query skeleton)
-- ---------------------------------------------------------------------
INSERT INTO hints (question_id, layer, body)
SELECT q.id, h.layer, h.body
FROM (VALUES
  ('customers-from-mumbai', 1, $$Where customers live is stored in the customers table.$$),
  ('customers-from-mumbai', 2, $$Filter rows with WHERE city = '...', then sort with ORDER BY.$$),
  ('customers-from-mumbai', 3, $$SELECT name
FROM customers
WHERE city = ___
ORDER BY ___;$$),

  ('top-rated-restaurants', 1, $$Ratings are in the restaurants table.$$),
  ('top-rated-restaurants', 2, $$"4.5 or higher" includes 4.5 itself. Which comparison operator does that?$$),
  ('top-rated-restaurants', 3, $$SELECT name, rating
FROM restaurants
WHERE rating ___ 4.5;$$),

  ('five-biggest-orders', 1, $$You need to sort the orders, then keep only the first few.$$),
  ('five-biggest-orders', 2, $$ORDER BY amount DESC sorts largest first. LIMIT cuts the list.$$),
  ('five-biggest-orders', 3, $$SELECT id, amount
FROM orders
ORDER BY ___
LIMIT ___;$$),

  ('names-starting-with-a', 1, $$You need a text pattern, not an exact match.$$),
  ('names-starting-with-a', 2, $$Use LIKE with the % wildcard, which matches any characters.$$),
  ('names-starting-with-a', 3, $$SELECT name
FROM customers
WHERE name LIKE '___';$$),

  ('orders-by-status', 1, $$You want one output row per status.$$),
  ('orders-by-status', 2, $$Group the rows by status and count each group with COUNT(*).$$),
  ('orders-by-status', 3, $$SELECT status, COUNT(*)
FROM orders
GROUP BY ___;$$),

  ('revenue-per-restaurant', 1, $$Not every order should be counted. Which ones should be left out?$$),
  ('revenue-per-restaurant', 2, $$Filter with WHERE status = 'DELIVERED' first, then GROUP BY restaurant_id and SUM(amount).$$),
  ('revenue-per-restaurant', 3, $$SELECT restaurant_id, SUM(amount)
FROM orders
WHERE ___
GROUP BY ___;$$),

  ('popular-cuisines', 1, $$Count restaurants per cuisine first, then keep only some of the groups.$$),
  ('popular-cuisines', 2, $$Conditions on a group's COUNT go in HAVING, not WHERE.$$),
  ('popular-cuisines', 3, $$SELECT cuisine, COUNT(*)
FROM restaurants
GROUP BY cuisine
HAVING ___;$$),

  ('customers-who-never-ordered', 1, $$You need both tables, and you must keep customers even when they have no orders.$$),
  ('customers-who-never-ordered', 2, $$A LEFT JOIN keeps every customer. Customers with no orders get NULL in the order columns.$$),
  ('customers-who-never-ordered', 3, $$SELECT c.name
FROM customers c
LEFT JOIN orders o ON o.customer_id = c.id
WHERE o.id IS ___;$$),

  ('cancelled-order-details', 1, $$The order, the customer's name and the restaurant's name live in three different tables.$$),
  ('cancelled-order-details', 2, $$JOIN customers on customer_id and restaurants on restaurant_id. Both tables have a name column, so use aliases.$$),
  ('cancelled-order-details', 3, $$SELECT o.id, c.name, r.name
FROM orders o
JOIN customers c ON ___
JOIN restaurants r ON ___
WHERE o.status = ___;$$),

  ('above-average-orders', 1, $$First you need the average amount, then compare each order with it.$$),
  ('above-average-orders', 2, $$Aggregates aren't allowed in WHERE, but a subquery that returns the average is.$$),
  ('above-average-orders', 3, $$SELECT id, amount
FROM orders
WHERE amount > (SELECT ___ FROM orders);$$),

  ('top-restaurant-per-city', 1, $$Step 1: delivered revenue per restaurant. Step 2: pick the top one in each city.$$),
  ('top-restaurant-per-city', 2, $$RANK() OVER (PARTITION BY city ORDER BY revenue DESC) ranks restaurants within each city. Put it in a CTE, then filter.$$),
  ('top-restaurant-per-city', 3, $$WITH revenue AS (
  SELECT r.city, r.name, SUM(o.amount) AS revenue,
         RANK() OVER (PARTITION BY ___ ORDER BY SUM(o.amount) DESC) AS rnk
  FROM restaurants r JOIN orders o ON o.restaurant_id = r.id
  WHERE o.status = 'DELIVERED'
  GROUP BY r.city, r.name
)
SELECT city, name, revenue FROM revenue WHERE rnk = ___;$$),

  ('running-daily-revenue', 1, $$First get delivered revenue per day. Then keep adding each day to the previous total.$$),
  ('running-daily-revenue', 2, $$SUM(...) OVER (ORDER BY order_date) gives a running total.$$),
  ('running-daily-revenue', 3, $$SELECT order_date, SUM(amount),
       SUM(SUM(amount)) OVER (ORDER BY ___)
FROM orders
WHERE status = 'DELIVERED'
GROUP BY order_date
ORDER BY order_date;$$),

  ('second-highest-salary', 1, $$If you sort and skip one row, the tie at the top will trick you.$$),
  ('second-highest-salary', 2, $$Find the highest salary first, then find the highest salary that is below it.$$),
  ('second-highest-salary', 3, $$SELECT MAX(salary)
FROM staff
WHERE salary < (SELECT ___ FROM staff);$$),

  ('earns-more-than-manager', 1, $$Each person's manager is also a row in the same staff table.$$),
  ('earns-more-than-manager', 2, $$Join staff to itself: one alias for the employee, one for the manager.$$),
  ('earns-more-than-manager', 3, $$SELECT e.name
FROM staff e
JOIN staff m ON m.id = ___
WHERE e.salary > ___;$$),

  ('second-order-per-customer', 1, $$Number each customer's orders in date order, then keep number 2.$$),
  ('second-order-per-customer', 2, $$ROW_NUMBER() OVER (PARTITION BY customer_id ORDER BY order_date) restarts at 1 for every customer.$$),
  ('second-order-per-customer', 3, $$SELECT customer_id, id, order_date
FROM (
  SELECT customer_id, id, order_date,
         ROW_NUMBER() OVER (PARTITION BY ___ ORDER BY ___) AS rn
  FROM orders
) numbered
WHERE rn = ___;$$)
) AS h(question_slug, layer, body)
JOIN questions q ON q.slug = h.question_slug;
