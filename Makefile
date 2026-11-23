.PHONY: setup test
setup:
	python -m pip install -r requirements.txt
	pnpm install

test:
	python -m unittest discover -s scripts -v
	python scripts/validate_data.py
