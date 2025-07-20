# Mini ATM Simulation

print("Welcome to the Mini ATM!")

# Step 1: Set up PIN and initial balance
def get_valid_pin():
    while True:
        pin = input("Set your PIN (4-6 digits): ").strip()
        if len(pin) >= 4 and len(pin) <= 6 and pin.isdigit():
            return pin
        else:
            print("Invalid PIN. Please enter 4-6 digits only.")

def get_valid_amount(prompt):
    while True:
        try:
            amount = float(input(prompt))
            if amount < 0:
                print("Amount cannot be negative. Please try again.")
                continue
            return amount
        except ValueError:
            print("Invalid input. Please enter a valid number.")

pin = get_valid_pin()
balance = get_valid_amount("Enter your initial balance: $")
print("\nATM Setup Complete!\n")

# Step 2: Start ATM system
while True:
    # Step 3: Prompt for PIN
    entered_pin = input("Enter your PIN to continue: ").strip()
    
    if entered_pin != pin:
        print("Incorrect PIN. Try again.\n")
        continue
    
    # Step 4: Display menu
    print("\n" + "="*30)
    print("        ATM MENU")
    print("="*30)
    print("1. Check Balance")
    print("2. Deposit")
    print("3. Withdraw")
    print("4. Exit")
    print("="*30)
    
    choice = input("Choose an option (1-4): ").strip()
    
    # Step 5: Handle choices
    if choice == "1":
        # Check balance
        print(f"\nYour current balance is: ${balance:.2f}\n")
    
    elif choice == "2":
        # Deposit money
        deposit = get_valid_amount("Enter the amount to deposit: $")
        if deposit > 0:
            balance += deposit
            print(f"Deposit successful! New balance is: ${balance:.2f}\n")
        else:
            print("Deposit amount must be greater than zero.\n")
    
    elif choice == "3":
        # Withdraw money
        withdraw = get_valid_amount("Enter the amount to withdraw: $")
        if withdraw > balance:
            print(f"Insufficient funds! Your balance is ${balance:.2f}\n")
        elif withdraw <= 0:
            print("Withdrawal amount must be greater than zero.\n")
        else:
            balance -= withdraw
            print(f"Withdrawal successful! New balance is: ${balance:.2f}\n")
    
    elif choice == "4":
        # Exit the ATM
        print("\nThank you for using the Mini ATM!")
        print("Have a great day!")
        break
    
    else:
        # Invalid option
        print("Invalid option. Please choose a valid menu option (1-4).\n")