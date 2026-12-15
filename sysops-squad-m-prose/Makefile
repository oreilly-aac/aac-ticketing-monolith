# Convenience targets. Everything here is also documented as plain commands in README.md.
#
# Retarget the image at any registry without touching source or manifests:
#   make image IMAGE_REGISTRY=ghcr.io/acme IMAGE_TAG=latest
#   make push  IMAGE_REGISTRY=harbor.example.com/team

IMAGE_REGISTRY ?=
IMAGE_REPOSITORY ?= sysops-squad-m
IMAGE_TAG ?= latest
IMAGE := $(if $(IMAGE_REGISTRY),$(IMAGE_REGISTRY)/,)$(IMAGE_REPOSITORY):$(IMAGE_TAG)

RELEASE ?= sysops-squad-m
NAMESPACE ?= default
KIND_CLUSTER ?= kind

.PHONY: build test image push kind-load minikube-load helm-lint helm-template install uninstall print-image

build:
	./mvnw -B package

test:
	./mvnw -B verify

image:
	docker build -t $(IMAGE) .

push:
	docker push $(IMAGE)

kind-load: image
	kind load docker-image $(IMAGE) --name $(KIND_CLUSTER)

minikube-load: image
	minikube image load $(IMAGE)

helm-lint:
	helm lint charts/sysops-squad-m

helm-template:
	helm template $(RELEASE) charts/sysops-squad-m --set image.repository=$(if $(IMAGE_REGISTRY),$(IMAGE_REGISTRY)/,)$(IMAGE_REPOSITORY) --set image.tag=$(IMAGE_TAG)

install:
	helm upgrade --install $(RELEASE) charts/sysops-squad-m --namespace $(NAMESPACE) --create-namespace \
	  --set image.repository=$(if $(IMAGE_REGISTRY),$(IMAGE_REGISTRY)/,)$(IMAGE_REPOSITORY) --set image.tag=$(IMAGE_TAG)

uninstall:
	helm uninstall $(RELEASE) --namespace $(NAMESPACE)

print-image:
	@echo $(IMAGE)
