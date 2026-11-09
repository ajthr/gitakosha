.PHONY: setup test
setup:
	pnpm install

test:
	python -m unittest discover -s scripts -v
